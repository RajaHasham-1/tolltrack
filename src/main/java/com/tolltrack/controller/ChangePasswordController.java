package com.tolltrack.controller;

import com.tolltrack.app.AppContext;import javafx.concurrent.Task;import javafx.fxml.FXML;import javafx.scene.control.*;import java.util.Arrays;
public final class ChangePasswordController{
 private final AppContext app;@FXML private PasswordField currentPassword,newPassword,confirmation;@FXML private Button save;@FXML private ProgressIndicator progress;@FXML private Label message;
 public ChangePasswordController(AppContext a){app=a;}
 @FXML private void initialize(){progress.setVisible(false);}
 @FXML private void submit(){char[] current=currentPassword.getText().toCharArray(),next=newPassword.getText().toCharArray(),confirm=confirmation.getText().toCharArray();save.setDisable(true);progress.setVisible(true);message.setText("Verifying and updating passwordâ€¦");Task<Void> task=new Task<>(){@Override protected Void call()throws Exception{app.passwordChange().change(current,next,confirm);return null;}};task.setOnSucceeded(e->{clear(current,next,confirm);save.setDisable(false);progress.setVisible(false);message.setText("Password changed successfully.");});task.setOnFailed(e->{clear(current,next,confirm);save.setDisable(false);progress.setVisible(false);Throwable ex=task.getException();message.setText(ex instanceof IllegalArgumentException||ex instanceof SecurityException?ex.getMessage():ex instanceof com.tolltrack.storage.StorageException?ex.getMessage():"Password could not be changed. Check data files and try again.");});Thread t=new Thread(task,"tolltrack-password-change");t.setDaemon(true);t.start();}
 private void clear(char[]... values){for(char[] v:values)Arrays.fill(v,'\0');currentPassword.clear();newPassword.clear();confirmation.clear();}
}




