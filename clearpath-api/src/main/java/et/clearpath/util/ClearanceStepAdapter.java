package et.clearpath.util;

import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import et.clearpath.model.ClearanceStep;
import et.clearpath.model.StepReviewer;

import java.io.IOException;

/**
 * Writes every step field, including empty comment, reviewer, and decided_at.
 */
public final class ClearanceStepAdapter extends TypeAdapter<ClearanceStep> {

  @Override
  public void write(JsonWriter out, ClearanceStep step) throws IOException {
    if (step == null) {
      out.nullValue();
      return;
    }
    out.beginObject();
    out.name("id").value(step.getId());
    out.name("officeId").value(step.getOfficeId());
    out.name("officeName").value(step.getOfficeName());
    out.name("officeType").value(step.getOfficeType());
    out.name("status").value(step.getStatus());
    writeNullable(out, "comment", step.getComment());
    out.name("reviewer");
    StepReviewer reviewer = step.getReviewer();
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
    writeNullable(out, "decidedAt", step.getDecidedAt());
    out.setSerializeNulls(previous);
    out.endObject();
  }

  @Override
  public ClearanceStep read(JsonReader in) {
    throw new UnsupportedOperationException("Clearance steps are write-only in API responses.");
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
