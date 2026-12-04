package raisetech.StudentManagementSystem.exception.handler;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import raisetech.StudentManagementSystem.exception.InvalidStatusChangeException;
import raisetech.StudentManagementSystem.exception.StudentCourseNotFoundException;
import raisetech.StudentManagementSystem.exception.TestException;

/**
 * 全コントローラー共通の例外処理クラスです。
 * どのコントローラーで例外が発生しても、ここで受け止めて、利用者に返すエラー内容（ステータスとメッセージ）を決めます。
 * コントローラーごとに同じ例外処理を書かなくてよいため、処理が1か所にまとまります。
 *
 * <p>【例外が発生したときの流れ】
 * <ol>
 *   <li>コントローラーのメソッドや、そこから呼ばれたServiceで、例外が投げられる（例：GET /testException で TestException）</li>
 *   <li>Springが、この例外を受け止められるメソッド（下の handle○○Exception）を探して呼ぶ</li>
 *   <li>ログに警告（WARN）を出力し、利用者にはステータスコードとメッセージを返す</li>
 * </ol>
 *
 * <p>【受け止める例外】
 * <ul>
 *   <li>TestException … 400。ログには、メッセージに加えて発生場所（スタックトレース）も出す</li>
 *   <li>StudentCourseNotFoundException … 404。指定したコースが、その受講生には見つからないとき</li>
 *   <li>InvalidStatusChangeException … 400。申込状況を、前の状態へ戻そうとしたとき</li>
 * </ul>
 * どの例外も、返事の本文は文字列のメッセージ（例外のメッセージ）です。
 * StudentCourseNotFoundExceptionとInvalidStatusChangeExceptionの2つ（申込状況の変更で使う）は、利用者の操作で起こる想定内のエラーなので、
 * ログにはメッセージだけをWARNで出し、スタックトレースは出しません。
 */
// @Slf4j：Lombokが、ログ出力用の log を自動で用意してくれる（log.warn(...) などが使える）
@Slf4j
// @RestControllerAdvice：全コントローラーで発生した例外を、ここでまとめて処理する目印
// （戻り値は、画面ではなくレスポンスボディ（JSONや文字列）として返される）
@RestControllerAdvice
public class GlobalExceptionHandler {

  /**
   * TestExceptionを受け止め、400とメッセージを返します。
   *
   * @param exception 発生したTestException
   * @return ステータス400（Bad Request）と、例外のメッセージ
   */
  // ① @ExceptionHandler：TestExceptionが投げられたら、このメソッドが呼ばれる
  @ExceptionHandler(TestException.class)
  public ResponseEntity<String> handleTestException(TestException exception) {
    // ② サーバー側のログに、警告（WARN）として例外の内容を出力する
    //    {} の部分に exception.getMessage() の値が入り、最後に exception を渡すと、発生場所（スタックトレース）も出力される
    log.warn("TestExceptionが発生しました：{}", exception.getMessage(), exception);
    // ③ 利用者側には、ステータス400（badRequest）と、例外のメッセージだけを返す
    //    （内部の詳細はログにだけ残し、利用者には見せない）
    return ResponseEntity.badRequest().body(exception.getMessage());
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
