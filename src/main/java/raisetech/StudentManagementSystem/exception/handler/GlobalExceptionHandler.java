package raisetech.StudentManagementSystem.exception.handler;

import jakarta.validation.ConstraintViolationException;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import raisetech.StudentManagementSystem.exception.DuplicateStudentCourseException;
import raisetech.StudentManagementSystem.exception.InvalidStatusChangeException;
import raisetech.StudentManagementSystem.exception.StudentCourseNotFoundException;
import raisetech.StudentManagementSystem.exception.StudentNotFoundException;

/**
 * 全コントローラー共通の例外処理クラスです。
 * どのコントローラーで例外が発生しても、ここで受け止めて、利用者に返すエラー内容（ステータスとメッセージ）を決めます。
 * コントローラーごとに同じ例外処理を書かなくてよいため、処理が1か所にまとまります。
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

  /**
   * StudentNotFoundException（指定した受講生が見つからない）を受け止め、404とメッセージを返します。
   *
   * @param exception 発生したStudentNotFoundException
   * @return ステータス404（Not Found）と、例外のメッセージ
   */
  @ExceptionHandler(StudentNotFoundException.class)
  public ResponseEntity<String> handleStudentNotFoundException(StudentNotFoundException exception) {
    log.warn("StudentNotFoundExceptionが発生しました：{}", exception.getMessage());
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(exception.getMessage());
  }

  /**
   * ConstraintViolationException（URLのIDなどの入力チェック違反）を受け止め、400とメッセージを返します。
   *
   * @param exception 発生したConstraintViolationException
   * @return ステータス400（Bad Request）と、違反した項目と理由
   */
  @ExceptionHandler(ConstraintViolationException.class)
  public ResponseEntity<String> handleConstraintViolationException(
      ConstraintViolationException exception) {
    String details = exception.getConstraintViolations().stream()
        .map(violation -> violation.getPropertyPath() + "：" + violation.getMessage())
        .sorted()
        .collect(Collectors.joining("、"));
    return validationError(details);
  }

  /**
   * MethodArgumentNotValidException（リクエストボディや検索条件の入力チェック違反）を受け止め、400とメッセージを返します。
   * 検索条件の型変換の失敗（年齢に文字を送ったなど）もここに届きます。
   *
   * @param exception 発生したMethodArgumentNotValidException
   * @return ステータス400（Bad Request）と、違反した項目と理由
   */
  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<String> handleMethodArgumentNotValidException(
      MethodArgumentNotValidException exception) {
    String details = exception.getBindingResult().getFieldErrors().stream()
        // 型変換の失敗のメッセージには内部のクラス名が含まれるので、決まった文にする
        .map(error -> error.getField() + "："
            + (error.isBindingFailure() ? "値の形式が正しくありません" : error.getDefaultMessage()))
        .sorted()
        .collect(Collectors.joining("、"));
    return validationError(details);
  }

  /**
   * HttpMessageNotReadableException（リクエストボディを読み取れない）を受け止め、400とメッセージを返します。
   *
   * @param exception 発生したHttpMessageNotReadableException
   * @return ステータス400（Bad Request）と、日本語のメッセージ
   */
  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<String> handleHttpMessageNotReadableException(
      HttpMessageNotReadableException exception) {
    log.warn("HttpMessageNotReadableExceptionが発生しました：{}", exception.getMessage());
    // 例外のメッセージには内部のクラス名が含まれるので、決まった文を返す
    return ResponseEntity.badRequest().body("リクエストの内容を読み取れません。JSONの形式と値を確認してください。");
  }

  /**
   * 入力チェック違反の返事を作ります。
   *
   * @param details 違反した項目と理由
   * @return ステータス400（Bad Request）と、メッセージ
   */
  private ResponseEntity<String> validationError(String details) {
    String message = "入力内容に誤りがあります。" + details;
    log.warn("入力チェックに違反しました：{}", message);
    return ResponseEntity.badRequest().body(message);
  }

  /**
   * StudentCourseNotFoundException（指定したコースが、その受講生には見つからない）を受け止め、404とメッセージを返します。
   *
   * @param exception 発生したStudentCourseNotFoundException
   * @return ステータス404（Not Found）と、例外のメッセージ
   */
  @ExceptionHandler(StudentCourseNotFoundException.class)
  public ResponseEntity<String> handleStudentCourseNotFoundException(
      StudentCourseNotFoundException exception) {
    log.warn("StudentCourseNotFoundExceptionが発生しました：{}", exception.getMessage());
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(exception.getMessage());
  }

  /**
   * InvalidStatusChangeException（申込状況を、前の状態へ戻そうとした）を受け止め、400とメッセージを返します。
   *
   * @param exception 発生したInvalidStatusChangeException
   * @return ステータス400（Bad Request）と、例外のメッセージ
   */
  @ExceptionHandler(InvalidStatusChangeException.class)
  public ResponseEntity<String> handleInvalidStatusChangeException(
      InvalidStatusChangeException exception) {
    log.warn("InvalidStatusChangeExceptionが発生しました：{}", exception.getMessage());
    return ResponseEntity.badRequest().body(exception.getMessage());
  }

  /**
   * DuplicateStudentCourseException（同じ名前のコースをすでに持っている）を受け止め、409とメッセージを返します。
   *
   * @param exception 発生したDuplicateStudentCourseException
   * @return ステータス409（Conflict）と、例外のメッセージ
   */
  @ExceptionHandler(DuplicateStudentCourseException.class)
  public ResponseEntity<String> handleDuplicateStudentCourseException(
      DuplicateStudentCourseException exception) {
    log.warn("DuplicateStudentCourseExceptionが発生しました：{}", exception.getMessage());
    return ResponseEntity.status(HttpStatus.CONFLICT).body(exception.getMessage());
  }
}
