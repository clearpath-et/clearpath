package et.clearpath.model;

/**
 * Standard API envelope: {@code { "success": boolean, "data": ... }}.
 */
public final class ApiResponse<T> {

  private final boolean success;
  private final T data;

  private ApiResponse(boolean success, T data) {
    this.success = success;
    this.data = data;
  }

  public static <T> ApiResponse<T> ok(T data) {
    return new ApiResponse<>(true, data);
  }

  public static <T> ApiResponse<T> fail(T data) {
    return new ApiResponse<>(false, data);
  }

  public boolean isSuccess() {
    return success;
  }

  public T getData() {
    return data;
  }
}
