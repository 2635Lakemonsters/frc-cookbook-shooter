package first.robot.constants;

import org.wpilib.math.system.DCMotor;

/**
 * Every number that describes the shooter.
 *
 * <p>Conventions, used everywhere in this project:
 *
 * <ul>
 *   <li>Speed is in wheel rotations per second (rps), acceleration in rps per second.
 *   <li>Positive is the direction that throws the ball out. Positive voltage turns the wheels that
 *       way.
 *   <li>Current limits are for each motor.
 * </ul>
 */
public final class ShooterConstants {
  // --- Hardware ---
  public static final int LEADER_ID = 5;
  public static final int FOLLOWER_ID = 6;

  /** True if the leader must turn clockwise to throw the ball out. Check this on the robot! */
  public static final boolean LEADER_CLOCKWISE_IS_FORWARD = false;

  /** The two motors face opposite ways on one shaft, so the follower must oppose the leader. */
  public static final boolean FOLLOWER_OPPOSES_LEADER = true;

  // --- Mechanism: the numbers the model is calculated from ---
  /**
   * Two Kraken X60s, without FOC. WPILib uses these figures for each motor at 12 V: stall torque
   * 7.157 N*m, stall current 374.4 A, free speed 6065 RPM.
   */
  public static final DCMotor MOTORS = DCMotor.getKrakenX60(2);

  /** Motor turns per wheel turn. The wheels are on the motor shaft. */
  public static final double GEARING = 1.0;

  // Moments of inertia from CAD, for one part each, in kg*m^2. (1 g*mm^2 = 1e-9 kg*m^2)
  public static final double WHEEL_INERTIA = 299_352e-9; // 2 of these
  public static final double PULLEY_INERTIA = 1_652e-9; // 4 of these
  public static final double SHAFT_INERTIA = 2_112.606e-9; // 1 of these

  /**
   * The spinning part inside one motor. We found no published figure, so it is left at 0. Step 7 of
   * the recipe says how to find out what it adds.
   */
  public static final double ROTOR_INERTIA = 0.0;

  /** Everything that spins, in kg*m^2. */
  public static final double MOMENT_OF_INERTIA =
      2 * WHEEL_INERTIA + 4 * PULLEY_INERTIA + SHAFT_INERTIA + 2 * ROTOR_INERTIA;

  public static final double WHEEL_DIAMETER = 0.1016; // m

  /** Limits the motor's torque, in amps (stator current). */
  public static final double STATOR_CURRENT_LIMIT = 60;

  /** Limits what the motor draws from the battery, in amps. */
  public static final double SUPPLY_CURRENT_LIMIT = 60;

  // --- Gains: all start at zero on purpose. You find each one in the recipe. ---
  public static final double KV = 0.0; // volts per rps (steps 2 and 3)
  public static final double KA = 0.0; // volts per rps of change each second (steps 2 and 4)
  public static final double KS = 0.0; // volts to overcome friction (step 3)
  public static final double KP = 0.0; // volts per rps of error (steps 5 and 6)

  // --- LQR: how much error, and how much voltage, is acceptable? ---
  public static final double LQR_VELOCITY_ERROR = 2.0; // rps
  public static final double LQR_VOLTS = 6.0; // V

  // --- Speeds, in rps ---
  public static final double SLOW = 40;
  public static final double FAST = 60;
  public static final double MAX_SPEED = 80;

  /** How close to the goal is close enough to shoot, in rps. */
  public static final double TOLERANCE = 2;

  /** How long the speed must stay that close before we trust it, in seconds. */
  public static final double READY_TIME = 0.1;

  // --- Used only by the simulation ---
  public static final double BALL_MASS = 0.215; // kg

  /** How long the ball touches the wheels. A guess: check it against video. */
  public static final double BALL_CONTACT_TIME = 0.03; // s

  /** Drag on coasting wheels, as the voltage needed to overcome it. A guess. */
  public static final double COAST_DRAG = 0.05; // V

  private ShooterConstants() {}
}
