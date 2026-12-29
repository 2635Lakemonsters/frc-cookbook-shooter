package first.robot.subsystems;

import static first.robot.constants.ShooterConstants.*;

import com.ctre.phoenix6.sim.ChassisReference;
import com.ctre.phoenix6.sim.TalonFXSimState;
import org.wpilib.math.system.Models;
import org.wpilib.simulation.FlywheelSim;
import org.wpilib.system.RobotController;
import org.wpilib.tunable.TunableDouble;
import org.wpilib.tunable.Tunables;

/**
 * Pretends to be the real shooter. Only created in simulation.
 *
 * <p>Each step: read both Talons' voltages, work out how the shaft turns, then tell the Talons what
 * their sensors would have seen.
 */
public class ShooterSimulation {
  /** Faster than the robot loop, because the real Talon also reacts faster than the robot loop. */
  public static final double PERIOD = 0.005; // s

  private final TalonFXSimState leader;
  private final TalonFXSimState follower;

  /** Friction, as the voltage needed to overcome it. The model in step 2 does not know about it. */
  private final TunableDouble friction = Tunables.addDouble("Shooter/Sim friction (V)", 0.0);

  private final FlywheelSim physics =
      new FlywheelSim(
          Models.angularVelocityFromPhysicalConstants(MOTORS, MOMENT_OF_INERTIA, GEARING), MOTORS);

  private double turns = 0.0; // of the shaft
  private double ballTimeLeft = 0.0;
  private double ballSpeedLossPerStep = 0.0; // radians/s

  public ShooterSimulation(Shooter shooter) {
    leader = shooter.leader.getSimState();
    follower = shooter.follower.getSimState();
    leader.Orientation =
        LEADER_CLOCKWISE_IS_FORWARD
            ? ChassisReference.Clockwise_Positive
            : ChassisReference.CounterClockwise_Positive;
    // The follower is mounted facing the other way, whatever the code believes.
    follower.Orientation =
        LEADER_CLOCKWISE_IS_FORWARD
            ? ChassisReference.CounterClockwise_Positive
            : ChassisReference.Clockwise_Positive;
  }

  /**
   * Puts a ball through the shooter. The ball is squeezed between the wheels and a fixed hood, and
   * rolls along the hood. Getting it rolling takes speed from the wheels, the same as if they had
   * suddenly picked up this much extra inertia: 7/20 * ball mass * (wheel radius)^2.
   */
  public void feedBall() {
    if (ballTimeLeft > 0.0) {
      return;
    }
    double radius = WHEEL_DIAMETER / 2;
    double ballInertia = 0.35 * BALL_MASS * radius * radius;
    double speedLost =
        physics.getAngularVelocity() * ballInertia / (MOMENT_OF_INERTIA + ballInertia);
    ballTimeLeft = BALL_CONTACT_TIME;
    ballSpeedLossPerStep = speedLost * PERIOD / BALL_CONTACT_TIME;
  }

  /** Advances the physics by {@link #PERIOD}. */
  public void update() {
    leader.setSupplyVoltage(RobotController.getBatteryVoltage());
    follower.setSupplyVoltage(RobotController.getBatteryVoltage());

    // Both motors push on one shaft. If they disagree, they cancel out.
    double volts = (leader.getMotorVoltage() + follower.getMotorVoltage()) / 2;
    applyVolts(volts);
    physics.update(PERIOD);

    if (ballTimeLeft > PERIOD / 2) {
      physics.setAngularVelocity(physics.getAngularVelocity() - ballSpeedLossPerStep);
      ballTimeLeft -= PERIOD;
    } else {
      ballTimeLeft = 0.0;
    }

    double speed = getTrueSpeed();
    turns += speed * PERIOD;
    leader.setRawRotorPosition(turns * GEARING);
    leader.setRotorVelocity(speed * GEARING);
    follower.setRawRotorPosition(turns * GEARING);
    follower.setRotorVelocity(speed * GEARING);
  }

  /** The true speed in rps. */
  public double getTrueSpeed() {
    return physics.getAngularVelocity() / (2 * Math.PI);
  }

  /** Friction always pushes against the motion, and can hold a still shaft in place. */
  private void applyVolts(double volts) {
    double drag = Math.max(0.0, friction.get());
    double speed = physics.getAngularVelocity();
    // A coasting motor draws no current. The simulated Talon reports exactly 0 V then, which the
    // physics would treat as braking, so give it the voltage the spinning motor makes instead.
    if (volts == 0.0) {
      volts = speed * GEARING / MOTORS.Kv;
      drag += COAST_DRAG;
    }
    if (Math.abs(speed) < 1.0 && Math.abs(volts) <= drag) {
      physics.setAngularVelocity(0.0);
      physics.setInputVoltage(0.0);
    } else {
      double direction = Math.abs(speed) < 1.0 ? volts : speed;
      physics.setInputVoltage(volts - Math.copySign(drag, direction));
    }
  }
}
