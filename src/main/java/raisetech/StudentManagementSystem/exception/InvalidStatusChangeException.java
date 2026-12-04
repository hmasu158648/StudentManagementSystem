package raisetech.StudentManagementSystem.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * 申込状況を、変更してはいけない状態へ変えようとしたときの例外です。
 * （申込状況は先へ進めるだけで、前の状態へ戻すことはできません）
 * 処理の外まで出ると、ステータスコード400（送った内容がまちがい）で返されます。
 */
// @ResponseStatus：この例外が処理の外まで出たとき、返事のステータスコードを400にする目印
// （実際に返す内容は、GlobalExceptionHandlerが、メッセージを本文にして決めている）
@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidStatusChangeException extends RuntimeException {

  /**
   * 例外を作ります。
   *
   * @param message 原因を説明するメッセージ
   */
  public InvalidStatusChangeException(String message) {
    super(message);
  }
}