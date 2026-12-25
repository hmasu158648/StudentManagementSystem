package raisetech.StudentManagementSystem.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import raisetech.StudentManagementSystem.data.StudentCourse;
import raisetech.StudentManagementSystem.data.StudentCourseStatus;
import raisetech.StudentManagementSystem.domain.StudentCourseStatusUpdateRequest;
import raisetech.StudentManagementSystem.domain.StudentDetail;
import raisetech.StudentManagementSystem.domain.StudentSearchCondition;
import raisetech.StudentManagementSystem.service.StudentService;

/**
 * 受講生の一覧取得・検索・新規登録・更新・コースの追加・申込状況の変更・コースの削除に関するリクエストを受け付けるRESTコントローラーです。
 * 処理結果は画面（テンプレート）ではなく、JSONなどのレスポンスボディとして返します。
 */
@Tag(name = "受講生管理", description = "受講生とコース情報を扱うAPI")
@Validated
@RequiredArgsConstructor
@RestController
public class StudentController {

  private final StudentService service;

  /**
   * 受講生一覧を、条件を指定して検索します。
   * 条件はクエリパラメータで受け取ります。例：GET /studentList?name=山田&minAge=20
   * 条件を何も指定しなければ、全件を返します。
   *
   * @param condition 検索条件（クエリパラメータ）
   * @return 条件に当てはまる受講生詳細の一覧
   */
  @Operation(
      summary = "受講生一覧取得（条件検索）",
      description = """
          受講生の一覧を、各受講生のコース情報と申込状況とあわせて取得します。条件を指定して絞り込めます。

          - 条件を何も指定しなければ、全件を返します
          - 複数の条件を指定した場合は、すべてに当てはまる受講生だけを返します
          - 名前、カナ名、コース名は部分一致、地域、性別、申込状況は完全一致です
          - コース名と申込状況を両方指定した場合は、同じ1つのコースで両方を満たす受講生を返します
          - コース名や申込状況で絞り込んでも、その受講生のすべてのコースを返します
          - 削除済み（isDeleted が true）の受講生も含まれます
          - 当てはまる受講生がいない場合は、空のリストを返します
          """,
      responses = {
          @ApiResponse(responseCode = "200", description = "取得成功",
              content = @Content(mediaType = "application/json",
                  array = @ArraySchema(schema = @Schema(implementation = StudentDetail.class)))),
          @ApiResponse(responseCode = "400",
              description = "年齢が負の数か数値でない、または申込状況の名前が正しくない場合",
              content = @Content)
      })
  @GetMapping("/studentList")
  public List<StudentDetail> getStudentList(
      @ParameterObject @Valid StudentSearchCondition condition) {
    return service.searchStudentList(condition);
  }

  /**
   * 受講生を1人検索します。
   * URLで指定されたIDの受講生情報とコース情報と申込状況を、受講生詳細としてまとめて返します。
   *
   * @param id URLに含まれる受講生ID
   * @return 該当する受講生詳細（レスポンスボディとして返されます）
   */
  @Operation(
      summary = "受講生取得",
      description = "指定したIDの受講生と、その受講生のコース情報をまとめて取得します。",
      responses = {
          @ApiResponse(responseCode = "200", description = "取得成功",
              content = @Content(mediaType = "application/json",
                  schema = @Schema(implementation = StudentDetail.class))),
          @ApiResponse(responseCode = "400", description = "IDが数値以外、または0以下の場合",
              content = @Content),
          @ApiResponse(responseCode = "404", description = "指定したIDの受講生が存在しない場合",
              content = @Content)
      })
  @GetMapping("/student/{id}")
  public StudentDetail getStudent(@Parameter(description = "受講生ID（1以上）", example = "1", required = true) @PathVariable @Min(1) Integer id) {
    return service.searchStudent(id);
  }

  /**
   * 入力された受講生情報を新規登録します。
   * リクエストボディ（JSON）で受け取った受講生詳細をもとに、受講生情報とコース情報を新規登録します。
   * 申込状況は、リクエストの値にかかわらず、各コースとも仮申込（TEMPORARY）で登録されます。
   *
   * @param studentDetail リクエストボディから受け取った受講生詳細
   * @return 登録した受講生詳細（ステータス200）
   */
  @Operation(
      summary = "受講生登録",
      description = """
          受講生とコース情報を新規登録します。
          
          - 受講生IDとコースIDは、データベースが自動で採番します（送信は不要です）
          - コースの開始日時には登録時の日時、終了日時にはその1年後が自動でセットされます
          - 削除フラグは、未削除（false）で登録されます
          - 登録後の受講生詳細（採番されたIDを含む）を返します
          """,
      requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
          description = "登録する受講生詳細",
          required = true,
          content = @Content(mediaType = "application/json",
              schema = @Schema(implementation = StudentDetail.class),
              examples = @ExampleObject(name = "登録例", value = """
                  {
                    "student": {
                      "name": "山田 太郎",
                      "kanaName": "ヤマダ タロウ",
                      "nickname": "タロウ",
                      "email": "taro@example.com",
                      "area": "兵庫県",
                      "age": 30,
                      "sex": "男性",
                      "remark": "特になし"
                    },
                    "studentCourseList": [
                      { "courseName": "Javaコース" }
                    ]
                  }
                  """))),
      responses = {
          @ApiResponse(responseCode = "200", description = "登録成功",
              content = @Content(mediaType = "application/json",
                  schema = @Schema(implementation = StudentDetail.class))),
          @ApiResponse(responseCode = "400", description = "入力チェックに違反した場合（名前が空、メールアドレスの形式が不正など）",
              content = @Content)
      })
  @PostMapping("/registerStudent")
  public ResponseEntity<StudentDetail> registerStudent(@RequestBody @Valid StudentDetail studentDetail) {
    StudentDetail responseStudentDetail = service.registerStudent(studentDetail);
    return ResponseEntity.ok(responseStudentDetail);
  }

  /**
   * 入力された内容で受講生情報を更新します。
   * リクエストボディ（JSON）で受け取った受講生詳細をもとに、
   * 受講生情報とコース情報を更新します。
   * 申込状況は、ここでは更新されません。変更は専用のAPI（updateStudentCourseStatus）で行います。
   *
   * @param studentDetail リクエストボディから受け取った受講生詳細
   * @return 更新処理の成功を示すメッセージ（ステータス200）
   */
  @Operation(
      summary = "受講生更新",
      description = """
          受講生とコース情報を更新します。
          
          - 受講生は、ID以外のすべての項目が更新対象です
          - 削除フラグ（isDeleted）を true にすると、データを消さずに削除済みとして扱います（論理削除）
          - 削除フラグを省略した場合は、今の値を変更しません
          - コース情報は、コース名のみ更新されます（開始日時・終了日時は変更されません）
          - 申込状況は更新されません（変更は PUT /students/{studentId}/courses/{courseId}/status を使います）
          """,
      responses = {
          @ApiResponse(responseCode = "200", description = "更新成功",
              content = @Content(mediaType = "text/plain",
                  schema = @Schema(type = "string", example = "更新処理が成功しました"))),
          @ApiResponse(responseCode = "400", description = "入力チェックに違反した場合",
              content = @Content),
          @ApiResponse(responseCode = "404",
              description = "受講生が存在しない、または指定した受講生のものではないコースが含まれる場合",
              content = @Content)
      }
  )
  @PutMapping("/updateStudent")
  public ResponseEntity<String> updateStudent(@RequestBody @Valid StudentDetail studentDetail) {
    service.updateStudent(studentDetail);
    return ResponseEntity.ok("更新処理が成功しました");
  }

  /**
   * 登録済みの受講生に、コースを1つ追加します。
   * 例：POST /students/1/courses に、本文 {"courseName": "Javaコース"} を送ります。
   *
   * @param studentId     受講生ID（URLに含まれる）
   * @param studentCourse 追加するコース情報（リクエストボディ。使うのはコース名だけ）
   * @return コース追加後の受講生詳細（ステータス200）
   */
  @Operation(
      summary = "コースの追加",
      description = """
          登録済みの受講生に、コースを1つ追加します。

          - 送るのはコース名（courseName）だけです。コースIDなどを送っても使いません
          - コースの開始日時には追加時の日時、終了日時にはその1年後が自動でセットされます
          - 申込状況は、仮申込（TEMPORARY）で作られます
          - その受講生が、名前が完全に同じコースをすでに持っている場合は409で、何も登録しません
          - 受講生が存在しない、または削除済み（isDeleted が true）の場合は404で、何も登録しません
          - コース追加後の受講生詳細（すべてのコースと申込状況を含む）を返します
          """,
      requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
          description = "追加するコース",
          required = true,
          content = @Content(mediaType = "application/json",
              schema = @Schema(implementation = StudentCourse.class),
              examples = @ExampleObject(name = "追加例", value = """
                  { "courseName": "AWSコース" }
                  """))),
      responses = {
          @ApiResponse(responseCode = "200", description = "追加成功",
              content = @Content(mediaType = "application/json",
                  schema = @Schema(implementation = StudentDetail.class))),
          @ApiResponse(responseCode = "400",
              description = "IDが0以下、コース名が空、またはコース名が51文字以上の場合",
              content = @Content),
          @ApiResponse(responseCode = "404",
              description = "受講生が存在しない、または削除済みの場合",
              content = @Content),
          @ApiResponse(responseCode = "409",
              description = "同じ名前のコースをすでに持っている場合",
              content = @Content)
      })
  @PostMapping("/students/{studentId}/courses")
  public ResponseEntity<StudentDetail> addStudentCourse(
      @Parameter(description = "受講生ID（1以上）", example = "1", required = true)
      @PathVariable @Min(1) Integer studentId,
      @RequestBody @Valid StudentCourse studentCourse) {
    StudentDetail studentDetail = service.addStudentCourse(studentId, studentCourse);
    return ResponseEntity.ok(studentDetail);
  }

  /**
   * 指定した受講生のコースの申込状況を変更します。
   * 変更後の申込状況を、リクエストボディ（JSON）で受け取ります。
   * 例：PUT /students/1/courses/3/status に、本文 {"status": "CONFIRMED"} を送ります。
   * 状態名は、TEMPORARY・CONFIRMED・IN_PROGRESS・COMPLETEDのどれかです。
   *
   * @param studentId 受講生ID（URLに含まれる）
   * @param courseId  コースID（URLに含まれる。受講生コース情報のid）
   * @param request   変更後の申込状況（リクエストボディ）
   * @return 変更後の申込状況（ステータス200）
   */
  @Operation(
      summary = "申込状況の変更",
      description = """
          指定した受講生のコースの申込状況を変更します。
          
          - 申込状況は、仮申込（TEMPORARY）→ 本申込（CONFIRMED）→ 受講中（IN_PROGRESS）→ 受講終了（COMPLETED）の順に進みます
          - 途中の状態を飛ばして、先へ進めることはできます（例：TEMPORARY → IN_PROGRESS）
          - 前の状態へ戻すことはできません（400）
          - 同じ状態への変更は成功します（状態は変わりません）
          - コースが存在しない、または指定した受講生のコースでない場合は404です
          - 変更後の申込状況を返します
          """,
      responses = {
          @ApiResponse(responseCode = "200", description = "変更成功",
              content = @Content(mediaType = "application/json",
                  schema = @Schema(implementation = StudentCourseStatus.class))),
          @ApiResponse(responseCode = "400",
              description = "IDが0以下、状態名が不正、状態が未指定、または前の状態へ戻そうとした場合",
              content = @Content),
          @ApiResponse(responseCode = "404",
              description = "コースが存在しない、または指定した受講生のコースでない場合",
              content = @Content)
      })
  @PutMapping("/students/{studentId}/courses/{courseId}/status")
  public ResponseEntity<StudentCourseStatus> updateStudentCourseStatus(
      @Parameter(description = "受講生ID（1以上）", example = "1", required = true)
      @PathVariable @Min(1) Integer studentId,
      @Parameter(description = "コースID（1以上。受講生コース情報のid）", example = "3", required = true)
      @PathVariable @Min(1) Integer courseId,
      @RequestBody @Valid StudentCourseStatusUpdateRequest request) {
    StudentCourseStatus updated =
        service.updateStudentCourseStatus(studentId, courseId, request.getStatus());
    return ResponseEntity.ok(updated);
  }

  /**
   * 指定した受講生のコースを、申込状況といっしょに削除します。
   * 例：DELETE /students/1/courses/3 で、受講生1のコース3と、その申込状況を削除します。
   *
   * @param studentId 受講生ID（URLに含まれる）
   * @param courseId  コースID（URLに含まれる。受講生コース情報のid）
   * @return 処理結果のメッセージ（ステータス200）
   */
  @Operation(
      summary = "コースの削除",
      description = """
          指定した受講生のコースを、そのコースの申込状況といっしょに削除します。

          - コースと申込状況は1対1のため、申込状況だけを削除するAPIはありません
          - データベースから実際に削除するため、元に戻せません
          - 申込状況がどの状態でも削除できます
          - 受講生は削除されません
          - コースが存在しない、または指定した受講生のコースでない場合は404で、何も削除しません
          """,
      responses = {
          @ApiResponse(responseCode = "200", description = "削除成功",
              content = @Content(mediaType = "text/plain",
                  schema = @Schema(type = "string", example = "削除処理が成功しました"))),
          @ApiResponse(responseCode = "400", description = "IDが数値以外、または0以下の場合",
              content = @Content),
          @ApiResponse(responseCode = "404",
              description = "コースが存在しない、または指定した受講生のコースでない場合",
              content = @Content)
      })
  @DeleteMapping("/students/{studentId}/courses/{courseId}")
  public ResponseEntity<String> deleteStudentCourse(
      @Parameter(description = "受講生ID（1以上）", example = "1", required = true)
      @PathVariable @Min(1) Integer studentId,
      @Parameter(description = "コースID（1以上。受講生コース情報のid）", example = "3", required = true)
      @PathVariable @Min(1) Integer courseId) {
    service.deleteStudentCourse(studentId, courseId);
    return ResponseEntity.ok("削除処理が成功しました");
  }
}
