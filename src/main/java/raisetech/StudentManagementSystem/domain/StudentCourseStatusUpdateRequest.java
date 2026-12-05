package raisetech.StudentManagementSystem.domain;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;
import raisetech.StudentManagementSystem.data.ApplicationStatus;

/**
 * 申込状況の変更を依頼するときに、リクエストボディ（JSON）で受け取る内容です。
 * 変更後の申込状況だけを受け取ります（どの受講生のどのコースかは、URLで指定します）。
 */
@Schema(description = "申込状況の変更リクエスト")
@Data
@NoArgsConstructor
public class StudentCourseStatusUpdateRequest {

  @Schema(description = "変更後の申込状況（TEMPORARY・CONFIRMED・IN_PROGRESS・COMPLETED）", example = "CONFIRMED")
  @NotNull
  private ApplicationStatus status;
}
