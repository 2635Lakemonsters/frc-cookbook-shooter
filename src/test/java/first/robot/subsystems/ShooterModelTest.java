package first.robot.subsystems;

import static first.robot.constants.ShooterConstants.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.wpilib.hardware.hal.HAL;
import org.wpilib.math.system.Models;
import org.wpilib.simulation.FlywheelSim;

/** Checks the calculated numbers against WPILib's flywheel physics. No motor controller involved. */
class ShooterModelTest {
  private final ShooterModel model = new ShooterModel(MOTORS, GEARING, MOMENT_OF_INERTIA);

  @BeforeAll
  static void startHal() {
    HAL.initialize();
  }

  private static FlywheelSim sim() {
    return new FlywheelSim(
        Models.angularVelocityFromPhysicalConstants(MOTORS, MOMENT_OF_INERTIA, GEARING), MOTORS);
  }

  /** Speed in rps after holding a voltage for some seconds, starting from rest. */
  private static double speed(double volts, double seconds) {
    var sim = sim();
    sim.setInputVoltage(volts);
    sim.update(seconds);
    return sim.getAngularVelocity() / (2 * Math.PI);
  }

  @Test
  void kvTimesSpeedGivesThatSpeed() {
    assertEquals(50.0, speed(model.kV * 50, 1.0), 0.1);
  }

  @Test
  void reaches63PercentAfterKaOverKvSeconds() {
    double timeConstant = model.kA / model.kV;
    assertEquals(50 * (1 - Math.exp(-1)), speed(model.kV * 50, timeConstant), 0.2);
  }

  @Test
  void ourStateSpaceModelMatchesWpilib() {
    var wpilib =
        Models.angularVelocityFromPhysicalConstants(MOTORS, MOMENT_OF_INERTIA, GEARING);
    // WPILib works in radians. A is the same, and its input matrix is 2 pi times ours.
    assertEquals(wpilib.getA(0, 0), model.stateSpace().getA(0, 0), 0.01);
    assertEquals(wpilib.getB(0, 0), model.stateSpace().getB(0, 0) * 2 * Math.PI, 0.01);
  }
}
