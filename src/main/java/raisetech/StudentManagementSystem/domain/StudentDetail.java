package raisetech.StudentManagementSystem.domain;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import raisetech.StudentManagementSystem.data.Student;
import raisetech.StudentManagementSystem.data.StudentCourse;
import raisetech.StudentManagementSystem.data.StudentCourseStatus;

/**
 * 受講生詳細（受講生1人分の情報と、その受講生が受講するコース情報の一覧、申込状況の一覧）をまとめたドメインオブジェクトです。
 * データベースの1つのテーブルに対応するのではなく、画面やAPI（JSON）でやり取りするために
 * 「受講生」と「そのコース一覧」を1セットにしたものです。
 */
// @Schema：Swagger UI（API仕様書の画面）に表示する、このクラスの説明（処理の動きには影響しない）
@Schema(description = "受講生詳細")
// @Data：Lombokが、getter・setter・toString・equals・hashCodeを自動で作ってくれる
@Data
// @NoArgsConstructor：引数なしのコンストラクターを自動で作る
//   （new StudentDetail() ができる。リクエストボディのJSONをこのクラスに変換するときにも使われる）
@NoArgsConstructor
// @AllArgsConstructor：全フィールドを引数に取るコンストラクターを自動で作る
//   （new StudentDetail(student, studentCourseList, studentCourseStatusList) のように、作成と同時に値をセットできる）
@AllArgsConstructor
public class StudentDetail {

  // 受講生1人分の基本情報（名前・メールアドレスなど）
  // @Valid：中のStudentに付けた入力チェック（必須・文字数など）も、あわせて確認する
  @Schema(description = "受講生の基本情報")
  @Valid
  private Student student;

  // その受講生が受講するコース情報の一覧（コースは複数持てるのでList）
  // @Valid：Listの中の各StudentCourseに付けた入力チェックも、1件ずつ確認する
  @Schema(description = "受講生が受講するコース情報の一覧")
  @Valid
  private List<StudentCourse> studentCourseList;

  // 各コースの申込状況の一覧（コースと申込状況は1対1なので、コースの数と同じ件数になる）
  // コース一覧（studentCourseList）と並べて持たせることで、コースと申込状況を1回のやり取りでまとめて扱える
  // 各申込状況の studentCourseId で、どのコースの状況か分かる
  // （新規登録のときは、リクエストで送られてきた値は使わず、Serviceが仮申込で登録する）
  @Schema(description = "各コースの申込状況の一覧")
  private List<StudentCourseStatus> studentCourseStatusList;
}
