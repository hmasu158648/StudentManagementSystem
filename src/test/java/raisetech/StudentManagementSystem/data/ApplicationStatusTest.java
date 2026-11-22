package raisetech.StudentManagementSystem.data;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * ApplicationStatus（申込状況）の状態変更ルールのテストです。
 * 「先に進むのは飛ばしてもよい、前に戻すのは禁止」というルールを確認します。
 */
class ApplicationStatusTest {

  // @ParameterizedTest：同じテストを、値だけ変えて何回も実行する
  // name：テスト結果に表示する名前（{0}・{1} に、1つ目・2つ目の値が入る）
  // @CsvSource：1行が1回分のテスト。カンマの左が今の状態、右が変更後の状態
  //   （文字列の "TEMPORARY" は、JUnitが自動で ApplicationStatus.TEMPORARY に変換してくれる）
  @ParameterizedTest(name = "{0} → {1} は変更できる")
  @CsvSource({
      "TEMPORARY, TEMPORARY",
      "TEMPORARY, CONFIRMED",
      "TEMPORARY, IN_PROGRESS",
      "TEMPORARY, COMPLETED",
      "CONFIRMED, IN_PROGRESS",
      "IN_PROGRESS, COMPLETED"
  })
  void 同じ状態または先の状態へは変更できること(ApplicationStatus current, ApplicationStatus next) {
    assertThat(current.canChangeTo(next)).isTrue();
  }

  @ParameterizedTest(name = "{0} → {1} は変更できない")
  @CsvSource({
      "CONFIRMED, TEMPORARY",
      "IN_PROGRESS, CONFIRMED",
      "COMPLETED, IN_PROGRESS",
      "COMPLETED, TEMPORARY"
  })
  void 前の状態へは戻せないこと(ApplicationStatus current, ApplicationStatus next) {
    assertThat(current.canChangeTo(next)).isFalse();
  }
}