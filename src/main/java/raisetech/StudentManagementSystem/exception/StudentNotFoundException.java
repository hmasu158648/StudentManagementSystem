package raisetech.StudentManagementSystem.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * 指定された受講生が見つからないときの例外です。
 * 処理の外まで出ると、ステータスコード404（見つからない）で返されます。
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class StudentNotFoundException extends RuntimeException {

  /**
   * 例外を作ります。
   *
   * @param message 原因を説明するメッセージ
   */
  public StudentNotFoundException(String message) {
    super(message);
  }
}
