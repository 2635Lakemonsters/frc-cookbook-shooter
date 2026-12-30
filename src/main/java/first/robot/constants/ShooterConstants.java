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
 *
 * <p>Search for TODO to find every value to replace with your own.
 */
public final class ShooterConstants {
  // --- Hardware ---
  // TODO: your CAN IDs.
  public static final int LEADER_ID = 5;
  public static final int FOLLOWER_ID = 6;

  // TODO: check on your robot.
  /** True if the leader must turn clockwise to throw the ball out. Check this on the robot! */
  public static final boolean LEADER_CLOCKWISE_IS_FORWARD = false;

  // TODO: check how your motors are mounted.
  /** The two motors face opposite ways on one shaft, so the follower must oppose the leader. */
  public static final boolean FOLLOWER_OPPOSES_LEADER = true;

  // --- Mechanism: the numbers the model is calculated from ---
  // TODO: your motor type, how many, and FOC or not.
  /**
   * Two Kraken X60s, without FOC. WPILib uses these figures for each motor at 12 V: stall torque
   * 7.157 N*m, stall current 374.4 A, free speed 6065 RPM.
   */
  public static final DCMotor MOTORS = DCMotor.getKrakenX60(2);

  // TODO: your gear ratio.
  /** Motor turns per wheel turn. The wheels are on the motor shaft. */
  public static final double GEARING = 1.0;

  // TODO: replace with your shooter's inertia.
  /**
   * SAMPLE moment of inertia of everything that spins except the motor rotors, in kg*m^2. Get the
   * REAL total from the CAD model of your actual shooter. (1 g*mm^2 = 1e-9 kg*m^2)
   */
  public static final double SHOOTER_INERTIA = 607_425e-9;

  /**
   * The spinning part inside one motor. We found no published figure, so it is left at 0. Step 7 of
   * the recipe says how to find out what it adds.
   */
  public static final double ROTOR_INERTIA = 0.0;

  /** Everything that spins, in kg*m^2. */
  public static final double MOMENT_OF_INERTIA = SHOOTER_INERTIA + 2 * ROTOR_INERTIA;

  // TODO: your wheels.
  public static final double WHEEL_DIAMETER = 0.1016; // m

  // TODO: choose current limits for your robot.
  /** Limits the motor's torque, in amps (stator current). */
  public static final double STATOR_CURRENT_LIMIT = 60;

  /** Limits what the motor draws from the battery, in amps. */
  public static final double SUPPLY_CURRENT_LIMIT = 60;

  // --- Gains: all start at zero on purpose. You find each one in the recipe. ---
  // TODO: find these for your robot with the recipe. Leave them at 0 until then.
  public static final double KV = 0.0; // volts per rps (steps 2 and 3)
  public static final double KA = 0.0; // volts per rps of change each second (steps 2 and 4)
  public static final double KS = 0.0; // volts to overcome friction (step 3)
  public static final double KP = 0.0; // volts per rps of error (steps 5 and 6)

  // --- LQR: how much error, and how much voltage, is acceptable? ---
  public static final double LQR_VELOCITY_ERROR = 2.0; // rps
  public static final double LQR_VOLTS = 6.0; // V

  // --- Speeds, in rps ---
  // TODO: your shooting speeds.
  public static final double SLOW = 40;
  public static final double FAST = 60;
  public static final double MAX_SPEED = 80;

  // TODO: how close your shots need, and for how long.
  /** How close to the goal is close enough to shoot, in rps. */
  public static final double TOLERANCE = 2;

  /** How long the speed must stay that close before we trust it, in seconds. */
  public static final double READY_TIME = 0.1;

  // --- Used only by the simulation ---
  // TODO: weigh your game piece, and time the contact and coast-down from video.
  public static final double BALL_MASS = 0.215; // kg

  /** How long the ball touches the wheels. A guess: check it against video. */
  public static final double BALL_CONTACT_TIME = 0.03; // s

  /** Drag on coasting wheels, as the voltage needed to overcome it. A guess. */
  public static final double COAST_DRAG = 0.05; // V

  private ShooterConstants() {}
}
