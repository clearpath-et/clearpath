package et.clearpath.util;

import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import et.clearpath.model.OfficeStepItem;
import et.clearpath.model.StepReviewer;

import java.io.IOException;

/**
 * Writes every office step queue field, including nullable comment, reviewer, and decidedAt.
 */
public final class OfficeStepItemAdapter extends TypeAdapter<OfficeStepItem> {

  @Override
  public void write(JsonWriter out, OfficeStepItem item) throws IOException {
    if (item == null) {
      out.nullValue();
      return;
    }
    out.beginObject();
    out.name("id").value(item.getId());
    out.name("requestId").value(item.getRequestId());
    out.name("studentName").value(item.getStudentName());
    out.name("universityId").value(item.getUniversityId());
    writeNullable(out, "departmentName", item.getDepartmentName());
    out.name("requestType").value(item.getRequestType());
    out.name("academicYear").value(item.getAcademicYear());
    out.name("requestStatus").value(item.getRequestStatus());
    writeNullable(out, "submittedAt", item.getSubmittedAt());
    out.name("officeId").value(item.getOfficeId());
    out.name("officeName").value(item.getOfficeName());
    out.name("officeType").value(item.getOfficeType());
    out.name("status").value(item.getStatus());
    writeNullable(out, "comment", item.getComment());
    writeReviewer(out, item.getReviewer());
    writeNullable(out, "decidedAt", item.getDecidedAt());
    out.endObject();
  }

  @Override
  public OfficeStepItem read(JsonReader in) {
    throw new UnsupportedOperationException("Office step items are write-only in API responses.");
  }

  private static void writeReviewer(JsonWriter out, StepReviewer reviewer) throws IOException {
    out.name("reviewer");
    boolean previous = out.getSerializeNulls();
    out.setSerializeNulls(true);
    if (reviewer == null) {
      out.nullValue();
    } else {
      out.beginObject();
      out.name("id").value(reviewer.getId());
      out.name("name").value(reviewer.getName());
      out.endObject();
    }
    out.setSerializeNulls(previous);
  }

  private static void writeNullable(JsonWriter out, String name, String value) throws IOException {
    out.name(name);
    boolean previous = out.getSerializeNulls();
    out.setSerializeNulls(true);
    if (value == null) {
      out.nullValue();
    } else {
      out.value(value);
    }
    out.setSerializeNulls(previous);
  }
}
