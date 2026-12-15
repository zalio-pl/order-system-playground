package dev.playground.orders;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModularityTests {

	@Test
	void modulesRespectBoundaries() {
		ApplicationModules.of(OrderSystemApplication.class).verify();
	}
}
