package raisetech.StudentManagementSystem.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * 受講生が、追加しようとしたコースと同じ名前のコースをすでに持っているときの例外です。
 * 処理の外まで出ると、ステータスコード409（すでにあるデータとぶつかる）で返されます。
 */
@ResponseStatus(HttpStatus.CONFLICT)
public class DuplicateStudentCourseException extends RuntimeException {

  /**
   * 例外を作ります。
   *
   * @param message 原因を説明するメッセージ
   */
  public DuplicateStudentCourseException(String message) {
    super(message);
  }
}
