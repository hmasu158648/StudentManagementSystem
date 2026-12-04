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
import raisetech.StudentManagementSystem.exception.InvalidStatusChangeException;
import raisetech.StudentManagementSystem.exception.StudentCourseNotFoundException;
import raisetech.StudentManagementSystem.exception.StudentNotFoundException;

/**
 * 全コントローラー共通の例外処理クラスです。
 * どのコントローラーで例外が発生しても、ここで受け止めて、利用者に返すエラー内容（ステータスとメッセージ）を決めます。
 * コントローラーごとに同じ例外処理を書かなくてよいため、処理が1か所にまとまります。
 *
 * <p>【例外が発生したときの流れ】
 * <ol>
 *   <li>コントローラーのメソッドや、そこから呼ばれたServiceで、例外が投げられる（例：GET /student/0 で入力チェックの例外）</li>
 *   <li>Springが、この例外を受け止められるメソッド（下の handle○○Exception）を探して呼ぶ</li>
 *   <li>ログに警告（WARN）を出力し、利用者にはステータスコードとメッセージを返す</li>
 * </ol>
 *
 * <p>【受け止める例外】
 * <ul>
 *   <li>StudentNotFoundException … 404。指定した受講生が見つからないとき</li>
 *   <li>StudentCourseNotFoundException … 404。指定したコースが、その受講生には見つからないとき</li>
 *   <li>InvalidStatusChangeException … 400。申込状況を、前の状態へ戻そうとしたとき</li>
 *   <li>ConstraintViolationException … 400。URLのIDなどが入力チェックに違反したとき</li>
 *   <li>MethodArgumentNotValidException … 400。リクエストボディが入力チェックに違反したとき</li>
 *   <li>HttpMessageNotReadableException … 400。リクエストボディを読み取れないとき</li>
 * </ul>
 * どの例外も、返事の本文は文字列のメッセージです。
 * どれも利用者の操作で起こる想定内のエラーなので、ログにはメッセージだけをWARNで出し、スタックトレースは出しません。
 */
// @Slf4j：Lombokが、ログ出力用の log を自動で用意してくれる（log.warn(...) などが使える）
@Slf4j
// @RestControllerAdvice：全コントローラーで発生した例外を、ここでまとめて処理する目印
// （戻り値は、画面ではなくレスポンスボディ（JSONや文字列）として返される）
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
   * MethodArgumentNotValidException（リクエストボディの入力チェック違反）を受け止め、400とメッセージを返します。
   *
   * @param exception 発生したMethodArgumentNotValidException
   * @return ステータス400（Bad Request）と、違反した項目と理由
   */
  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<String> handleMethodArgumentNotValidException(
      MethodArgumentNotValidException exception) {
    String details = exception.getBindingResult().getFieldErrors().stream()
        .map(error -> error.getField() + "：" + error.getDefaultMessage())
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
    // 例外のメッセージには内部のクラス名が含まれるので、利用者には決まった文を返す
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
  // ① @ExceptionHandler：StudentCourseNotFoundExceptionが投げられたら、このメソッドが呼ばれる
  @ExceptionHandler(StudentCourseNotFoundException.class)
  public ResponseEntity<String> handleStudentCourseNotFoundException(
      StudentCourseNotFoundException exception) {
    // ② サーバー側のログに、警告（WARN）としてメッセージを出力する
    //    （利用者の指定ミスで起こる、想定内のエラーなので、スタックトレースは出さない）
    log.warn("StudentCourseNotFoundExceptionが発生しました：{}", exception.getMessage());
    // ③ 利用者側には、ステータス404（Not Found）と、例外のメッセージを返す
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(exception.getMessage());
  }

  /**
   * InvalidStatusChangeException（申込状況を、前の状態へ戻そうとした）を受け止め、400とメッセージを返します。
   *
   * @param exception 発生したInvalidStatusChangeException
   * @return ステータス400（Bad Request）と、例外のメッセージ
   */
  // ① @ExceptionHandler：InvalidStatusChangeExceptionが投げられたら、このメソッドが呼ばれる
  @ExceptionHandler(InvalidStatusChangeException.class)
  public ResponseEntity<String> handleInvalidStatusChangeException(
      InvalidStatusChangeException exception) {
    // ② サーバー側のログに、警告（WARN）としてメッセージを出力する
    //    （利用者の操作で起こる、想定内のエラーなので、スタックトレースは出さない）
    log.warn("InvalidStatusChangeExceptionが発生しました：{}", exception.getMessage());
    // ③ 利用者側には、ステータス400（Bad Request）と、例外のメッセージを返す
    return ResponseEntity.badRequest().body(exception.getMessage());
  }
}
