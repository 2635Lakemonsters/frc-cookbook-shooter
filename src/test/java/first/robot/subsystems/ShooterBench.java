package first.robot.subsystems;

import static first.robot.constants.ShooterConstants.*;

import com.ctre.phoenix6.controls.NeutralOut;
import com.ctre.phoenix6.unmanaged.Unmanaged;
import java.util.function.Consumer;
import org.wpilib.backend.NetworkTablesTunableBackend;
import org.wpilib.hardware.hal.HAL;
import org.wpilib.hardware.hal.RobotMode;
import org.wpilib.networktables.NetworkTableInstance;
import org.wpilib.simulation.DriverStationSim;
import org.wpilib.telemetry.DiscardTelemetryBackend;
import org.wpilib.telemetry.TelemetryRegistry;
import org.wpilib.tunable.TunableRegistry;
import org.wpilib.tunable.Tunables;

/** Runs the real Shooter code against the simulated shooter, without the simulator window. */
class ShooterBench implements AutoCloseable {
  final Shooter shooter;
  final ShooterSimulation simulation;

  ShooterBench() {
    HAL.initialize();
    DriverStationSim.setDsAttached(true);
    DriverStationSim.setRobotMode(RobotMode.TELEOPERATED);
    DriverStationSim.setEnabled(true);
    DriverStationSim.notifyNewData();
    TunableRegistry.registerBackend(
        "", new NetworkTablesTunableBackend(NetworkTableInstance.getDefault(), "/Tunables"));
    TelemetryRegistry.registerBackend("", new DiscardTelemetryBackend());

    // The simulated Talons outlive each test, so forget where the last test left them.
    shooter = new Shooter();
    shooter.leader.setControl(new NeutralOut());
    var model = new ShooterModel(MOTORS, GEARING, MOMENT_OF_INERTIA);
    shooter.setGains(model.kV, model.kA, 0.0, 0.4);
    simulation = new ShooterSimulation(shooter);
    run(0.6, t -> {});
  }

  /** Runs for some seconds. The Talon simulation runs in real time, so this does too. */
  void run(double seconds, Consumer<Double> every20ms) {
    long start = System.nanoTime();
    int steps = (int) Math.round(seconds / ShooterSimulation.PERIOD);
    for (int i = 0; i < steps; i++) {
      long due = start + (long) (i * ShooterSimulation.PERIOD * 1e9);
      while (System.nanoTime() < due) {
        Thread.onSpinWait();
      }
      Unmanaged.feedEnable(100);
      simulation.update();
      shooter.measure();
      if (i % 4 == 0) {
        shooter.periodic();
        every20ms.accept(i * ShooterSimulation.PERIOD);
      }
    }
  }

  @Override
  public void close() {
    shooter.close();
    for (String name :
        new String[] {"kV", "kA", "kS", "kP", "Test volts", "Sim friction (V)"}) {
      Tunables.remove("Shooter/" + name);
    }
  }
}
