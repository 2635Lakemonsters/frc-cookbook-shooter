package first.robot.subsystems;

import static first.robot.constants.ShooterConstants.*;

import com.ctre.phoenix6.BaseStatusSignal;
import com.ctre.phoenix6.CANBus;
import com.ctre.phoenix6.StatusCode;
import com.ctre.phoenix6.StatusSignal;
import com.ctre.phoenix6.configs.Slot0Configs;
import com.ctre.phoenix6.configs.TalonFXConfiguration;
import com.ctre.phoenix6.controls.Follower;
import com.ctre.phoenix6.controls.VelocityVoltage;
import com.ctre.phoenix6.controls.VoltageOut;
import com.ctre.phoenix6.hardware.TalonFX;
import com.ctre.phoenix6.signals.InvertedValue;
import com.ctre.phoenix6.signals.MotorAlignmentValue;
import com.ctre.phoenix6.signals.NeutralModeValue;
import org.wpilib.command2.Command;
import org.wpilib.command2.SubsystemBase;
import org.wpilib.math.filter.Debouncer;
import org.wpilib.telemetry.Telemetry;
import org.wpilib.tunable.TunableDouble;
import org.wpilib.tunable.Tunables;
import org.wpilib.units.measure.AngularVelocity;
import org.wpilib.units.measure.Current;
import org.wpilib.units.measure.Voltage;

/** The shooter. This is the code that runs on the robot; it does not know about simulation. */
public class Shooter extends SubsystemBase implements AutoCloseable {
  final TalonFX leader = new TalonFX(LEADER_ID, new CANBus());
  final TalonFX follower = new TalonFX(FOLLOWER_ID, new CANBus());

  // FOC is off so the motors match DCMotor.getKrakenX60 in the model.
  private final VelocityVoltage speedRequest = new VelocityVoltage(0).withEnableFOC(false);
  private final VoltageOut voltsRequest = new VoltageOut(0).withEnableFOC(false);

  private final StatusSignal<AngularVelocity> velocity = leader.getVelocity(false);
  private final StatusSignal<Voltage> volts = leader.getMotorVoltage(false);
  private final StatusSignal<Current> leaderAmps = leader.getStatorCurrent(false);
  private final StatusSignal<Current> followerAmps = follower.getStatorCurrent(false);
  private final StatusSignal<Current> batteryAmps = leader.getSupplyCurrent(false);

  // Gains you can change while the program runs.
  private final TunableDouble kV = Tunables.addDouble("Shooter/kV", KV);
  private final TunableDouble kA = Tunables.addDouble("Shooter/kA", KA);
  private final TunableDouble kS = Tunables.addDouble("Shooter/kS", KS);
  private final TunableDouble kP = Tunables.addDouble("Shooter/kP", KP);
  private final TunableDouble testVolts = Tunables.addDouble("Shooter/Test volts", 0.0);

  private Slot0Configs gains = readGains();

  private double goal = 0.0;

  // "At speed" means close to the goal for a little while, not just passing through.
  private final Debouncer ready = new Debouncer(READY_TIME, Debouncer.DebounceType.RISING);
  private boolean atSpeed = false;

  // Measures each dip in speed, such as the one a ball causes.
  private boolean dipping = false;
  private double dipStart;
  private double dip;
  private double lastDip = 0.0;
  private double lastRecovery = 0.0;

  public Shooter() {
    var config = new TalonFXConfiguration();
    config.MotorOutput.Inverted =
        LEADER_CLOCKWISE_IS_FORWARD
            ? InvertedValue.Clockwise_Positive
            : InvertedValue.CounterClockwise_Positive;
    // Coast, so the wheels spin down by themselves.
    config.MotorOutput.NeutralMode = NeutralModeValue.Coast;
    config.Slot0 = gains;
    config.CurrentLimits.StatorCurrentLimitEnable = true;
    config.CurrentLimits.StatorCurrentLimit = STATOR_CURRENT_LIMIT;
    config.CurrentLimits.SupplyCurrentLimitEnable = true;
    config.CurrentLimits.SupplyCurrentLimit = SUPPLY_CURRENT_LIMIT;

    check("leader", leader.getConfigurator().apply(config));
    check("follower", follower.getConfigurator().apply(config));

    // Both motors turn one shaft, so only one of them does the thinking.
    var alignment =
        FOLLOWER_OPPOSES_LEADER ? MotorAlignmentValue.Opposed : MotorAlignmentValue.Aligned;
    check("follower", follower.setControl(new Follower(LEADER_ID, alignment)));

    // Speed is read more often than the rest, because a ball only dips it for a moment.
    BaseStatusSignal.setUpdateFrequencyForAll(200, velocity);
    BaseStatusSignal.setUpdateFrequencyForAll(100, volts, leaderAmps, followerAmps, batteryAmps);

    // For step 6 of the recipe.
    var model = new ShooterModel(MOTORS, GEARING, MOMENT_OF_INERTIA);
    System.out.printf(
        "LQR suggests: kP = %.2f V/rps%n", model.lqr(LQR_VELOCITY_ERROR, LQR_VOLTS, 0.005));
  }

  private static void check(String device, StatusCode status) {
    if (!status.isOK()) {
      System.err.println("Shooter " + device + " configuration failed: " + status);
    }
  }

  /** Spins to a speed, then finishes. The Talon keeps holding the speed afterwards. */
  public Command spinUp(double rps) {
    return run(() -> setSpeed(rps))
        .until(this::atSpeed)
        .withName("Shooter to " + Math.round(rps) + " rps");
  }

  /** Lets the wheels coast to a stop. */
  public Command coast() {
    return runOnce(this::stop).withName("Shooter coast");
  }

  /**
   * Applies the "Test volts" value. There is no feedforward and no feedback. At 0 the motors are
   * left to coast, because asking a Talon for 0 V would brake.
   */
  public Command applyTestVolts() {
    return runEnd(
            () -> {
              double value = Math.clamp(testVolts.get(), -1.0, 8.0);
              if (value == 0.0) {
                stop();
              } else {
                setVolts(value);
              }
            },
            this::stop)
        .withName("Shooter test volts");
  }

  public void setSpeed(double rps) {
    double newGoal = Math.clamp(rps, 0.0, MAX_SPEED);
    if (newGoal != goal) {
      resetReady();
      goal = newGoal;
    }
    leader.setControl(speedRequest.withVelocity(goal));
  }

  public void setVolts(double value) {
    goal = 0.0;
    resetReady();
    leader.setControl(voltsRequest.withOutput(value));
  }

  /**
   * Forgets the last request. Without this, the Talon would carry on with its old request as soon
   * as the robot is enabled again.
   */
  public void stop() {
    goal = 0.0;
    resetReady();
    leader.stopMotor();
  }

  private void resetReady() {
    ready.calculate(false);
    atSpeed = false;
    dipping = false;
  }

  /** True when it is safe to feed a ball, as of the last {@link #measure()}. */
  public boolean atSpeed() {
    return atSpeed;
  }

  /** Speed in rps, as of the last {@link #measure()}. */
  public double getSpeed() {
    return velocity.getValueAsDouble();
  }

  /** How far the speed fell in the last dip, in rps. */
  public double getLastDip() {
    return lastDip;
  }

  /** How long the last dip took to get back within tolerance, in seconds. */
  public double getLastRecovery() {
    return lastRecovery;
  }

  /**
   * Reads the speed and watches for dips. {@code Robot} calls this every 5 ms, which is faster than
   * the robot loop.
   */
  public void measure() {
    velocity.refresh();
    boolean close = goal > 0.0 && Math.abs(goal - getSpeed()) < TOLERANCE;
    measureDip(close);
    atSpeed = ready.calculate(close);
    Telemetry.log("Shooter/Velocity (rps)", getSpeed());
  }

  /** Applies changed gains and publishes the plots. */
  @Override
  public void periodic() {
    BaseStatusSignal.refreshAll(volts, leaderAmps, followerAmps, batteryAmps);

    var latest = readGains();
    if (!latest.serialize().equals(gains.serialize())) {
      leader.getConfigurator().apply(latest);
      gains = latest;
    }

    Telemetry.log("Shooter/Goal (rps)", goal);
    Telemetry.log("Shooter/Volts", volts.getValueAsDouble());
    Telemetry.log("Shooter/Leader current (A)", leaderAmps.getValueAsDouble());
    Telemetry.log("Shooter/Follower current (A)", followerAmps.getValueAsDouble());
    Telemetry.log("Shooter/Leader supply current (A)", batteryAmps.getValueAsDouble());
    Telemetry.log("Shooter/At speed", atSpeed);
    Telemetry.log("Shooter/Last dip (rps)", lastDip);
    Telemetry.log("Shooter/Last recovery (s)", lastRecovery);
  }

  private void measureDip(boolean close) {
    double now = System.nanoTime() / 1e9;
    if (atSpeed && !close && goal > 0.0) {
      dipping = true;
      dipStart = now;
      dip = 0.0;
    }
    if (!dipping) {
      return;
    }
    dip = Math.max(dip, goal - getSpeed());
    if (close) {
      dipping = false;
      lastDip = dip;
      lastRecovery = now - dipStart;
    }
  }

  /** Replaces the tunable gains. The tests use this, so they work before you've found yours. */
  void setGains(double v, double a, double s, double p) {
    kV.set(v);
    kA.set(a);
    kS.set(s);
    kP.set(p);
  }

  private Slot0Configs readGains() {
    return new Slot0Configs()
        .withKV(kV.get())
        .withKA(kA.get())
        .withKS(kS.get())
        .withKP(kP.get());
  }

  @Override
  public void close() {
    leader.close();
    follower.close();
  }
}
