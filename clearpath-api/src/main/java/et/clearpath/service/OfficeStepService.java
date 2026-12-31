package et.clearpath.service;

import et.clearpath.dao.OfficeStepDao;
import et.clearpath.filter.RolePaths;
import et.clearpath.model.ApiException;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.OfficeStepItem;
import et.clearpath.model.StepDecisionRequest;
import et.clearpath.model.StepDecisionResult;
import jakarta.servlet.http.HttpServletResponse;

import java.sql.SQLException;
import java.util.List;

/**
 * Lets office staff and department heads list their own steps and approve or reject them.
 */
public class OfficeStepService {

  static final String BAD_ID = "Enter a valid step id.";
  static final String NOT_FOUND = "That clearance step was not found.";
  static final String FORBIDDEN = StepOwnershipPolicy.STEP_FORBIDDEN;
  static final String ROLE_FORBIDDEN = StepOwnershipPolicy.ROLE_FORBIDDEN;
  static final String NO_OFFICE = StepOwnershipPolicy.NO_OFFICE;
  static final String NO_DEPARTMENT = StepOwnershipPolicy.NO_DEPARTMENT;
  static final String ALREADY_DECIDED = "This clearance step has already been decided.";
  static final String INACTIVE_REQUEST = "This clearance request is no longer active.";

  private final SessionLookup sessionLookup;
  private final StepStore stepStore;
  private final StudentDecisionMail studentMail;

  public OfficeStepService() {
    AuthService authService = new AuthService();
    OfficeStepDao stepDao = new OfficeStepDao();
    this.sessionLookup = authService::me;
    this.stepStore = new DaoStore(stepDao);
    this.studentMail = new StudentDecisionMail();
  }

  OfficeStepService(SessionLookup sessionLookup, StepStore stepStore) {
    this(sessionLookup, stepStore, StudentDecisionMail.noop());
  }

  OfficeStepService(SessionLookup sessionLookup, StepStore stepStore, StudentDecisionMail studentMail) {
    this.sessionLookup = sessionLookup;
    this.stepStore = stepStore;
    this.studentMail = studentMail;
  }

  public List<OfficeStepItem> list(String token, String rawStatus) {
    CurrentUser user = requireOfficeReviewer(token);
    String status = OfficeStepValidator.normalizeStatus(rawStatus);
    try {
      if (RolePaths.DEPARTMENT_HEAD.equals(user.getRole())) {
        return stepStore.findForDepartment(user.getDepartment().getId(), status);
      }
      return stepStore.findForOffice(user.getOffice().getId(), status);
    } catch (SQLException exception) {
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not load clearance steps. Try again.");
    }
  }

  public StepDecisionResult approve(String token, String idText, StepDecisionRequest body) {
    CurrentUser user = requireOfficeReviewer(token);
    long stepId = parseId(idText);
    String comment = OfficeStepValidator.normalizeApproveComment(body);
    return decide(user, stepId, "APPROVED", comment);
  }

  public StepDecisionResult reject(String token, String idText, StepDecisionRequest body) {
    CurrentUser user = requireOfficeReviewer(token);
    long stepId = parseId(idText);
    String reason = OfficeStepValidator.requireRejectReason(body);
    StepDecisionResult result = decide(user, stepId, "REJECTED", reason);
    studentMail.sendRejected(result.getRequestId(), result.getStep().getOfficeName(), reason);
    return result;
  }

  private StepDecisionResult decide(
      CurrentUser user, long stepId, String decisionStatus, String comment) {
    try {
      OfficeStepDao.StoredStep stored = stepStore.findForDecision(stepId);
      if (stored == null) {
        throw notFound();
      }
      StepOwnershipPolicy.requireCanDecide(
          user, stored.officeId(), stored.officeType(), stored.studentDepartmentId());
      if (!isActiveRequest(stored.requestStatus())) {
        throw new ApiException(HttpServletResponse.SC_CONFLICT, INACTIVE_REQUEST);
      }
      if (!"PENDING".equals(stored.stepStatus())) {
        throw new ApiException(HttpServletResponse.SC_CONFLICT, ALREADY_DECIDED);
      }
      return stepStore.decide(
          stepId,
          user.getId(),
          decisionStatus,
          comment,
          locked -> StepOwnershipPolicy.canDecide(
              user, locked.officeId(), locked.officeType(), locked.studentDepartmentId()));
    } catch (OfficeStepDao.StepNotFoundException exception) {
      throw notFound();
    } catch (OfficeStepDao.StepForbiddenException exception) {
      throw new ApiException(HttpServletResponse.SC_FORBIDDEN, FORBIDDEN);
    } catch (OfficeStepDao.StepConflictException exception) {
      throw new ApiException(HttpServletResponse.SC_CONFLICT, exception.getMessage());
    } catch (SQLException exception) {
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not save the decision. Try again.");
    }
  }

  private CurrentUser requireOfficeReviewer(String token) {
    return StepOwnershipPolicy.requireReviewer(sessionLookup.find(token));
  }

  private static boolean isActiveRequest(String status) {
    return "SUBMITTED".equals(status)
        || "IN_PROGRESS".equals(status)
        || "READY_FOR_REGISTRAR".equals(status);
  }

  private static long parseId(String idText) {
    try {
      long id = Long.parseLong(idText);
      if (id < 1) {
        throw new NumberFormatException("id");
      }
      return id;
    } catch (NumberFormatException exception) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, BAD_ID);
    }
  }

  private static ApiException notFound() {
    return new ApiException(HttpServletResponse.SC_NOT_FOUND, NOT_FOUND);
  }

  @FunctionalInterface
  interface SessionLookup {
    CurrentUser find(String token);
  }

  interface StepStore {
    List<OfficeStepItem> findForOffice(long officeId, String status) throws SQLException;

    List<OfficeStepItem> findForDepartment(long departmentId, String status) throws SQLException;

    OfficeStepDao.StoredStep findForDecision(long stepId) throws SQLException;

    StepDecisionResult decide(
        long stepId,
        long reviewerId,
        String decisionStatus,
        String comment,
        OfficeStepDao.OwnershipCheck ownershipCheck) throws SQLException;
  }

  private record DaoStore(OfficeStepDao stepDao) implements StepStore {
    @Override
    public List<OfficeStepItem> findForOffice(long officeId, String status) throws SQLException {
      return stepDao.findForOffice(officeId, status);
    }

    @Override
    public List<OfficeStepItem> findForDepartment(long departmentId, String status)
        throws SQLException {
      return stepDao.findForDepartment(departmentId, status);
    }

    @Override
    public OfficeStepDao.StoredStep findForDecision(long stepId) throws SQLException {
      return stepDao.findForDecision(stepId);
    }

    @Override
    public StepDecisionResult decide(
        long stepId,
        long reviewerId,
        String decisionStatus,
        String comment,
        OfficeStepDao.OwnershipCheck ownershipCheck) throws SQLException {
      return stepDao.decide(stepId, reviewerId, decisionStatus, comment, ownershipCheck);
    }
  }
}
