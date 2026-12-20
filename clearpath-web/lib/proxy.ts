import { NextResponse } from "next/server";

const HOP_BY_HOP = new Set([
  "connection",
  "keep-alive",
  "proxy-authenticate",
  "proxy-authorization",
  "te",
  "trailers",
  "transfer-encoding",
  "upgrade",
  "host",
  "content-length",
]);

const FORWARDED_REQUEST_HEADERS = ["accept", "authorization", "content-type", "cookie"];

export function apiOrigin(): string {
  const configured = process.env.CLEARPATH_API_ORIGIN ?? "http://127.0.0.1:8080";
  let url: URL;
  try {
    url = new URL(configured);
  } catch {
    throw new Error("CLEARPATH_API_ORIGIN is not a valid URL");
  }
  if (url.protocol !== "http:" && url.protocol !== "https:") {
    throw new Error("CLEARPATH_API_ORIGIN must use http or https");
  }
  return url.origin;
}

export function upstreamUrl(origin: string, path: string[], search: string): URL | null {
  if (
    path.length === 0 ||
    path.some(
      (segment) =>
        segment.length === 0 ||
        segment === "." ||
        segment === ".." ||
        segment.includes("/") ||
        segment.includes("\\"),
    )
  ) {
    return null;
  }

  const url = new URL(origin);
  url.pathname = `/api/${path.map((segment) => encodeURIComponent(segment)).join("/")}`;
  url.search = search;
  return url;
}

export function forwardRequestHeaders(incoming: Headers): Headers {
  const headers = new Headers();
  for (const name of FORWARDED_REQUEST_HEADERS) {
    const value = incoming.get(name);
    if (value) headers.set(name, value);
  }
  return headers;
}

export function forwardResponseHeaders(
  upstream: Headers,
  apiBase: string,
  publicOrigin: string,
): Headers {
  const headers = new Headers();

  upstream.forEach((value, key) => {
    const name = key.toLowerCase();
    if (name === "set-cookie" || HOP_BY_HOP.has(name)) return;
    if (name === "location") {
      headers.set(key, rewriteLocation(value, apiBase, publicOrigin));
      return;
    }
    headers.append(key, value);
  });

  const cookies = upstream.getSetCookie?.() ?? [];
  const setCookies = cookies.length > 0 ? cookies : compact(upstream.get("set-cookie"));
  for (const cookie of setCookies) {
    headers.append("set-cookie", cookie);
  }

  return headers;
}

function rewriteLocation(location: string, apiBase: string, publicOrigin: string): string {
  if (location.startsWith(apiBase)) {
    return `${publicOrigin}${location.slice(apiBase.length)}`;
  }
  return location;
}

function compact(value: string | null): string[] {
  return value ? [value] : [];
}

export async function proxyToApi(request: Request, path: string[]): Promise<Response> {
  const origin = apiOrigin();
  const target = upstreamUrl(origin, path, new URL(request.url).search);
  if (!target) {
    return NextResponse.json({ success: false, error: "That API path was not found." }, { status: 400 });
  }

  const hasBody = request.method !== "GET" && request.method !== "HEAD";

  try {
    const upstream = await fetch(target, {
      method: request.method,
      headers: forwardRequestHeaders(request.headers),
      body: hasBody ? await request.arrayBuffer() : undefined,
      redirect: "manual",
      cache: "no-store",
    });

    return new Response(upstream.body, {
      status: upstream.status,
      statusText: upstream.statusText,
      headers: forwardResponseHeaders(upstream.headers, origin, new URL(request.url).origin),
    });
  } catch {
    return NextResponse.json(
      { success: false, error: "The API did not answer. Try again." },
      { status: 502 },
    );
  }
}
