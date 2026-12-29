package first.robot.subsystems;

import static first.robot.constants.ShooterConstants.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Checks the robot code and the simulated devices together. Takes a few seconds: it is real time. */
class ShooterTest {
  @Test
  void bothMotorsPushTheShooterForward() {
    try (var bench = new ShooterBench()) {
      bench.shooter.setVolts(3.0);
      bench.run(0.8, t -> {});
      // If the two motors fought each other, the shaft would not turn at all.
      var model = new ShooterModel(MOTORS, GEARING, MOMENT_OF_INERTIA);
      assertEquals(3.0 / model.kV, bench.simulation.getTrueSpeed(), 1.0);
      assertEquals(bench.simulation.getTrueSpeed(), bench.shooter.getSpeed(), 1.0);
    }
  }

  @Test
  void spinsUpToSpeed() {
    try (var bench = new ShooterBench()) {
      bench.shooter.setSpeed(FAST);
      assertFalse(bench.shooter.atSpeed());
      bench.run(1.0, t -> {});
      assertEquals(FAST, bench.simulation.getTrueSpeed(), 1.0);
      assertTrue(bench.shooter.atSpeed());
    }
  }

  @Test
  void coastsWhenStopped() {
    try (var bench = new ShooterBench()) {
      bench.shooter.setSpeed(FAST);
      bench.run(0.5, t -> {});
      bench.shooter.stop();
      bench.run(0.5, t -> {});
      assertTrue(bench.simulation.getTrueSpeed() > FAST / 2);
    }
  }

  @Test
  void recoversAfterABall() {
    try (var bench = new ShooterBench()) {
      bench.shooter.setSpeed(FAST);
      bench.run(1.0, t -> {});
      bench.simulation.feedBall();
      bench.run(1.0, t -> {});
      assertTrue(bench.shooter.getLastDip() > TOLERANCE);
      assertTrue(bench.shooter.getLastRecovery() < 0.5);
      assertTrue(bench.shooter.atSpeed());
    }
  }
}
