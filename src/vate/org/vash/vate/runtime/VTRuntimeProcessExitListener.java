package org.vash.vate.runtime;

public class VTRuntimeProcessExitListener implements Runnable
{
  private final VTRuntimeProcess runtimeProcess;
  private final Process javaProcess;
  
  public VTRuntimeProcessExitListener(VTRuntimeProcess runtimeProcess, Process javaProcess)
  {
    this.runtimeProcess = runtimeProcess;
    this.javaProcess = javaProcess;
  }
  
//  public void finalize()
//  {
//    if (process != null && process.isAlive())
//    {
//      process.destroy();
//    }
//  }
  
  public void run()
  {
    Thread.currentThread().setName(getClass().getSimpleName());
    
    if (runtimeProcess != null)
    {
      try
      {
        runtimeProcess.waitFor();
      }
      catch (Throwable e)
      {
        
      }
      if (runtimeProcess.isRestart())
      {
        try
        {
          Thread.sleep(1000);
        }
        catch (Throwable e)
        {
          
        }
        while (!runtimeProcess.restart())
        {
          try
          {
            Thread.sleep(1000);
          }
          catch (Throwable e)
          {
            
          }
        }
      }
      else
      {
        runtimeProcess.stop();
      }
    }
    else
    {
      try
      {
        javaProcess.waitFor();
      }
      catch (Throwable e)
      {
        
      }
    }
  }
}