package et.clearpath.model;

/**
 * One certificate PDF ready to send to the owner or the registrar.
 */
public record CertificateDownload(String fileName, byte[] pdf) {
}
