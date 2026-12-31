package et.clearpath.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClearanceServiceTest {

  private final ClearanceService clearanceService = new ClearanceService();

  @Test
  void threeApprovalsLeaveTheRequestInProgress() {
    String status = clearanceService.nextRequestStatus(
        "IN_PROGRESS",
        List.of("APPROVED", "APPROVED", "APPROVED", "PENDING"));

    assertEquals("IN_PROGRESS", status);
    assertFalse(clearanceService.allFourOfficesApproved(
        List.of("APPROVED", "APPROVED", "APPROVED", "PENDING")));
  }

  @Test
  void fourthApprovalSetsReadyForRegistrar() {
    String status = clearanceService.nextRequestStatus(
        "IN_PROGRESS",
        List.of("APPROVED", "APPROVED", "APPROVED", "APPROVED"));

    assertEquals("READY_FOR_REGISTRAR", status);
    assertTrue(clearanceService.allFourOfficesApproved(
        List.of("APPROVED", "APPROVED", "APPROVED", "APPROVED")));
  }

  @Test
  void aRejectedOrPendingStepKeepsTheRequestInProgress() {
    assertEquals(
        "IN_PROGRESS",
        clearanceService.nextRequestStatus(
            "IN_PROGRESS",
            List.of("APPROVED", "REJECTED", "PENDING", "PENDING")));
    assertEquals(
        "IN_PROGRESS",
        clearanceService.nextRequestStatus(
            "SUBMITTED",
            List.of("APPROVED", "PENDING", "PENDING", "PENDING")));
  }

  @Test
  void aRecheckMovesAReadyRequestBackToInProgress() {
    String status = clearanceService.nextRequestStatus(
        "READY_FOR_REGISTRAR",
        List.of("APPROVED", "APPROVED", "APPROVED", "PENDING"));

    assertEquals("IN_PROGRESS", status);
  }

  @Test
  void completedAndCancelledRequestsStayClosed() {
    assertEquals(
        "COMPLETED",
        clearanceService.nextRequestStatus(
            "COMPLETED",
            List.of("APPROVED", "APPROVED", "APPROVED", "APPROVED")));
    assertEquals(
        "CANCELLED",
        clearanceService.nextRequestStatus(
            "CANCELLED",
            List.of("PENDING", "PENDING", "PENDING", "PENDING")));
  }

  @Test
  void fewerThanFourStepsCannotOpenTheRegistrar() {
    assertFalse(clearanceService.allFourOfficesApproved(List.of("APPROVED", "APPROVED", "APPROVED")));
    assertEquals(
        "IN_PROGRESS",
        clearanceService.nextRequestStatus(
            "IN_PROGRESS",
            List.of("APPROVED", "APPROVED", "APPROVED")));
  }

  @Test
  void aFifthApprovedOfficeStillOpensTheRegistrar() {
    String status = clearanceService.nextRequestStatus(
        "IN_PROGRESS",
        List.of("APPROVED", "APPROVED", "APPROVED", "APPROVED", "APPROVED"));

    assertEquals("READY_FOR_REGISTRAR", status);
    assertTrue(clearanceService.allOfficesApproved(
        List.of("APPROVED", "APPROVED", "APPROVED", "APPROVED", "APPROVED")));
  }

  @Test
  void aPendingFinanceStepKeepsTheRequestInProgress() {
    assertEquals(
        "IN_PROGRESS",
        clearanceService.nextRequestStatus(
            "IN_PROGRESS",
            List.of("APPROVED", "APPROVED", "APPROVED", "APPROVED", "PENDING")));
  }
}
