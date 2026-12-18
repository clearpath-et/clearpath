import { proxyToApi } from "@/lib/proxy";

/**
 * Browser calls stay on this origin (`/api/*` on port 3000).
 * Cookies are copied onto the Tomcat request and each Set-Cookie is returned.
 */
async function handle(request: Request, context: { params: Promise<{ path: string[] }> }) {
  const { path } = await context.params;
  return proxyToApi(request, path);
}

export const GET = handle;
export const POST = handle;
export const PUT = handle;
export const PATCH = handle;
export const DELETE = handle;
export const HEAD = handle;
