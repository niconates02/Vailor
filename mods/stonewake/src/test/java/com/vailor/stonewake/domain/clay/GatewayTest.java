package com.vailor.stonewake.domain.clay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class GatewayTest {
	@Test
	void whicheverWayAGateFacesPlacesAreFoundAgain() {
		for (int[] in : List.of(new int[] {1, 0}, new int[] {-1, 0}, new int[] {0, 1}, new int[] {0, -1})) {
			Gateway gate = new Gateway(10.5, 20.5, in[0], in[1]);
			double x = gate.toX(3, 2), z = gate.toZ(3, 2);
			assertEquals(3, gate.depth(x, z), 1.0E-9);
			assertEquals(2, gate.aside(x, z), 1.0E-9);
			assertTrue(gate.depth(10.5 - in[0], 20.5 - in[1]) < 0, "in front of it");
		}
	}
}
