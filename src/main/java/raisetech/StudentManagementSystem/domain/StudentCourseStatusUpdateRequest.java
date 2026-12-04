package raisetech.StudentManagementSystem.domain;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;
import raisetech.StudentManagementSystem.data.ApplicationStatus;

/**
 * 申込状況の変更を依頼するときに、リクエストボディ（JSON）で受け取る内容です。
 * 変更後の申込状況だけを受け取ります（どの受講生のどのコースかは、URLで指定します）。
 *
 * <p>【たとえ話】
 * 「申込状況の変更届」という紙のようなものです。
 * 紙には「新しい状態」だけを書き、「だれの、どのコースか」は宛先（URL）で伝えます。
 *
 * <p>【送るJSONの例】
 * <pre>
 * { "status": "CONFIRMED" }
 * </pre>
 */
// @Schema：Swagger UI（API説明のページ）に表示する説明文。プログラムの動きには関係しない
@Schema(description = "申込状況の変更リクエスト")
// @Data：getter・setterなど、よく使うメソッドをLombok（自動で書いてくれる道具）が作ってくれる目印
@Data
// @NoArgsConstructor：引数のないコンストラクタ（空の状態で作る入り口）を自動で作る目印。
// JSONからこのクラスの中身を作るときに使われる
@NoArgsConstructor
public class StudentCourseStatusUpdateRequest {

  // 変更後の申込状況。@NotNull：指定がない（null）場合は入力チェックで400になる
  // （400＝「送られた内容がまちがっているよ」というエラー）
  // TEMPORARY・CONFIRMED・IN_PROGRESS・COMPLETED以外の文字は、JSONを変換する段階で400になる
  // （それぞれ 仮申込・本申込・受講中・受講終了 を表す）
  @Schema(description = "変更後の申込状況（TEMPORARY・CONFIRMED・IN_PROGRESS・COMPLETED）", example = "CONFIRMED")
  @NotNull
  private ApplicationStatus status;
}