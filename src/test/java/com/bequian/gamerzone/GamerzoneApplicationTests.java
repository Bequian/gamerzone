package com.bequian.gamerzone;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

@SpringBootTest(properties = {
    "gamerzone.user.password=test-user",
    "gamerzone.admin.password=test-admin",
    "gamerzone.organizador.password=test-org"
})
class GamerzoneApplicationTests {

	@Test
	void contextLoads(ApplicationContext contexto) {
		// El contexto completo levanta con la configuración de pruebas (H2)
		assertThat(contexto.getBean(GamerzoneApplication.class)).isNotNull();
	}

	@Test
	void mainArrancaSpringBootConLaClasePrincipal() {
		// Se simula SpringApplication.run para comprobar el punto de entrada sin abrir el puerto 8080
		String[] args = {"--spring.profiles.active=test"};
		try (MockedStatic<SpringApplication> spring = mockStatic(SpringApplication.class)) {
			GamerzoneApplication.main(args);
			spring.verify(() -> SpringApplication.run(GamerzoneApplication.class, args));
		}
	}

}
