package first.robot;

import static first.robot.constants.ShooterConstants.*;

import first.robot.constants.DriverConstants;
import first.robot.subsystems.Shooter;
import first.robot.subsystems.ShooterSimulation;
import org.wpilib.command2.CommandScheduler;
import org.wpilib.command2.Commands;
import org.wpilib.command2.button.CommandGamepad;
import org.wpilib.command2.button.RobotModeTriggers;
import org.wpilib.framework.TimedRobot;

public class Robot extends TimedRobot {
  private final Shooter shooter = new Shooter();
  private final CommandGamepad driver =
      new CommandGamepad(DriverConstants.DRIVER_CONTROLLER_PORT);

  public Robot() {
    configureBindings();
    addPeriodic(shooter::measure, 0.005);

    if (isSimulation()) {
      var simulation = new ShooterSimulation(shooter);
      addPeriodic(simulation::update, ShooterSimulation.PERIOD);
      // There is no feeder yet, so only the simulator can fire a ball.
      driver.faceUp().onTrue(Commands.runOnce(simulation::feedBall)); // Keyboard 0: V
    }
  }

  private void configureBindings() {
    // Teleoperated: press a button to choose a speed.
    driver.faceDown().onTrue(shooter.coast()); // Keyboard 0: Z
    driver.faceRight().onTrue(shooter.spinUp(SLOW)); // Keyboard 0: X
    driver.faceLeft().onTrue(shooter.spinUp(FAST)); // Keyboard 0: C

    // Utility: send a fixed voltage, to check the model before trusting any gains.
    RobotModeTriggers.utility().whileTrue(shooter.applyTestVolts());

    RobotModeTriggers.disabled()
        .onTrue(Commands.runOnce(shooter::stop, shooter).ignoringDisable(true));
  }

  @Override
  public void robotPeriodic() {
    CommandScheduler.getInstance().run();
  }
}
