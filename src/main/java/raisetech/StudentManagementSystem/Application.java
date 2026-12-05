package raisetech.StudentManagementSystem;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 受講生管理システムを起動するためのメインクラスです。
 * このクラスのmainメソッドを実行すると、Spring Bootアプリケーションが立ち上がります。
 */
@OpenAPIDefinition(
    info = @Info(
        title = "受講生管理システム",
        description = "受講生とコース情報の検索・登録・更新・削除を行うAPIです。",
        version = "1.0.0"))
@SpringBootApplication
public class Application {

  public static void main(String[] args) {
    SpringApplication.run(Application.class, args);
  }
}
