package raisetech.StudentManagementSystem;

import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

/**
 * WARファイルとして外部のTomcatなどにデプロイするときの、アプリケーション起動の入り口となるクラスです。
 * 普段のmainメソッド(Application)での起動ではなく、外部のサーバーがアプリを起動するときに使われます。
 */
public class ServletInitializer extends SpringBootServletInitializer {

	@Override
	protected SpringApplicationBuilder configure(SpringApplicationBuilder application) {
		return application.sources(Application.class);
	}

}
