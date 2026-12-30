package et.clearpath.model;

/**
 * Fields printed on the one-page clearance certificate.
 */
public record CertificateDetails(
    String studentName,
    String universityId,
    String requestType,
    String academicYear,
    String verificationCode,
    String issuedAt) {
}
