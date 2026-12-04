package raisetech.StudentManagementSystem.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * 指定された受講生が持つコースの中に、指定されたコースが見つからないときの例外です。
 * コースが存在しない場合と、コースが別の受講生のものである場合の、どちらも含みます。
 * 処理の外まで出ると、ステータスコード404（見つからない）で返されます。
 */
// @ResponseStatus：この例外が処理の外まで出たとき、返事のステータスコードを指定した番号にする目印
// （実際に返す内容は、GlobalExceptionHandlerが、メッセージを本文にして決めている）
@ResponseStatus(HttpStatus.NOT_FOUND)
public class StudentCourseNotFoundException extends RuntimeException {

  /**
   * 例外を作ります。
   *
   * @param message 原因を説明するメッセージ
   */
  public StudentCourseNotFoundException(String message) {
    super(message);
  }
}