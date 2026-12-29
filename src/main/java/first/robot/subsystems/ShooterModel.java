package first.robot.subsystems;

import org.wpilib.math.controller.LinearQuadraticRegulator;
import org.wpilib.math.linalg.VecBuilder;
import org.wpilib.math.numbers.N1;
import org.wpilib.math.system.DCMotor;
import org.wpilib.math.system.LinearSystem;
import org.wpilib.math.system.Models;

/**
 * Predicts how the shooter behaves, using only its motors, gearing and inertia.
 *
 * <p>The whole model is one line: {@code volts = kV * velocity + kA * acceleration}
 *
 * <p>Spoiler: this does the calculations from step 2 of the recipe. Try them yourself first. The
 * tests use this class to check your answers.
 */
public class ShooterModel {
  /** Volts for each rotation/s of speed. */
  public final double kV;

  /** Extra volts for each rotation/s^2 of acceleration. */
  public final double kA;

  public ShooterModel(DCMotor motors, double gearing, double momentOfInertia) {
    // WPILib gets these the way step 2 does: R = 12 V / stall current, Kt = stall torque / stall
    // current. For two motors it doubles the current, which halves R.
    double torquePerVolt = gearing * motors.Kt / motors.R;

    // torque = inertia * acceleration, with acceleration in radians/s^2
    kA = momentOfInertia * 2 * Math.PI / torquePerVolt;
    // cancels the voltage a spinning motor generates. motors.Kv is in (radians/s) per volt.
    kV = gearing * 2 * Math.PI / motors.Kv;
  }

  /** The same model in the form WPILib calls "state-space". */
  public LinearSystem<N1, N1, N1> stateSpace() {
    return Models.angularVelocityFromSysId(kV, kA);
  }

  /**
   * Lets LQR choose kP.
   *
   * @param velocityError acceptable speed error, in rotations/s
   * @param volts voltage we are willing to spend on correcting errors
   * @param loopSeconds how often the controller really sees new measurements
   */
  public double lqr(double velocityError, double volts, double loopSeconds) {
    var lqr =
        new LinearQuadraticRegulator<N1, N1, N1>(
            stateSpace(), VecBuilder.fill(velocityError), VecBuilder.fill(volts), loopSeconds);
    return lqr.getK().get(0, 0);
  }
}
