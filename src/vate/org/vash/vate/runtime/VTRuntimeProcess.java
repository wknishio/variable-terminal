package org.vash.vate.runtime;

import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.vash.vate.nativeutils.VTMainNativeUtils;
import org.vash.vate.reflection.VTReflectionUtils;

import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.WinNT;

public class VTRuntimeProcess
{
  private final String command;
  private final ProcessBuilder builder;
  private final ExecutorService executorService;
  private final InputStream inputRedirect;
  private final OutputStream outputRedirect;
  private final boolean closeInputRedirect;
  private final boolean closeOutputRedirect;
  private volatile boolean restart;
  private final long timeout;
  
  private Process process;
  private InputStream in;
  private InputStream err;
  private OutputStream out;
  private VTRuntimeProcessDataRedirector outputDataRedirector;
  private VTRuntimeProcessDataRedirector inputDataRedirector;
  // private VTRuntimeProcessOutputConsumer errorConsumer;
  private VTRuntimeProcessExitListener exitListener;
  private VTRuntimeProcessTimeoutKill timeoutKill;
  
  private static Method processDestroyForciblyMethod;
  private static Method processWaitForMethod;
  
  static
  {
    try
    {
      processDestroyForciblyMethod = Class.forName("java.lang.Process").getDeclaredMethod("destroyForcibly");
      processWaitForMethod = Class.forName("java.lang.Process").getDeclaredMethod("waitFor", new Class[] {Long.class, TimeUnit.class});
    }
    catch (Throwable t)
    {
      
    }
  }
  
  public VTRuntimeProcess(String command, ProcessBuilder builder, ExecutorService executorService, InputStream inputRedirect, OutputStream outputRedirect, boolean closeInputRedirect, boolean closeOutputRedirect, boolean restart, long timeout)
  {
    this.command = command;
    this.builder = builder;
    this.executorService = executorService;
    this.inputRedirect = inputRedirect;
    this.outputRedirect = outputRedirect;
    this.closeOutputRedirect = closeOutputRedirect;
    this.closeInputRedirect = closeInputRedirect;
    this.restart = restart;
    this.timeout = timeout;
  }
  
//  public void finalize()
//  {
//    destroy();
//  }
  
  public ProcessBuilder getBuilder()
  {
    return builder;
  }
  
//  private class VTRuntimeProcessKill implements Runnable
//  {
//    public void run()
//    {
//      kill();
//    }
//    
//  }
  
  public long getPID()
  {
    return getProcessID(process);
  }
  
  public void start() throws Throwable
  {
    this.process = builder.start();
    this.in = process.getInputStream();
    this.err = process.getErrorStream();
    this.out = process.getOutputStream();
    
    this.exitListener = new VTRuntimeProcessExitListener(this, null);
    executorService.execute(exitListener);
    
    if (inputRedirect != null)
    {
      this.inputDataRedirector = new VTRuntimeProcessDataRedirector(inputRedirect, out, closeInputRedirect);
      executorService.execute(inputDataRedirector);
      // executor.execute(errorConsumer);
    }
    
    if (outputRedirect != null)
    {
      this.outputDataRedirector = new VTRuntimeProcessDataRedirector(in, outputRedirect, closeOutputRedirect);
      executorService.execute(outputDataRedirector);
      // executor.execute(errorConsumer);
    }
    
    // executor.execute(errorConsumer);
    
    if (timeout > 0)
    {
      this.timeoutKill = new VTRuntimeProcessTimeoutKill(this, timeout);
      executorService.execute(timeoutKill);
    }
  }
  
  /*
   * public boolean isRunning() { try { process.exitValue(); return false; }
   * catch (IllegalThreadStateException e) { return true; } }
   */
  
  public Integer getExitValue()
  {
    try
    {
      return process.exitValue();
    }
    catch (Throwable e)
    {
      return null;
    }
  }
  
  public String getCommand()
  {
    return command;
  }
  
  public int waitFor() throws InterruptedException
  {
    return process.waitFor();
  }
  
  public InputStream getIn()
  {
    return in;
  }
  
  public InputStream getErr()
  {
    return err;
  }
  
  public OutputStream getOut()
  {
    return out;
  }
  
  public long getTimeout()
  {
    return timeout;
  }
  
  public void setRestart(boolean restart)
  {
    this.restart = restart;
  }
  
  public boolean isRestart()
  {
    return this.restart;
  }
  
  public boolean hasOutputRedirect()
  {
    return outputRedirect != null;
  }
  
  public boolean hasInputRedirect()
  {
    return inputRedirect != null;
  }
  
  public boolean isAlive()
  {
    return isAlive(process);
  }
  
  public boolean restart()
  {
    try
    {
      stop();
      start();
      return true;
    }
    catch (Throwable t)
    {
      
    }
    return false;
  }
  
  public void stop()
  {
    // executor.execute(killer);
    kill();
  }
  
  private void kill()
  {
    if (timeoutKill != null)
    {
      try
      {
        timeoutKill.stop();
      }
      catch (Throwable e)
      {
        
      }
    }
    
    if (inputDataRedirector != null)
    {
      try
      {
        inputDataRedirector.stop();
      }
      catch (Throwable e)
      {
        
      }
    }
    
    if (outputDataRedirector != null)
    {
      try
      {
        outputDataRedirector.stop();
      }
      catch (Throwable e)
      {
        
      }
    }
    
    if (in != null)
    {
      try
      {
        in.close();
      }
      catch (Throwable e)
      {
        
      }
    }
    
    if (out != null)
    {
      try
      {
        out.close();
      }
      catch (Throwable e)
      {
        
      }
    }
    
    if (process != null && isAlive(process))
    {
      killProcess(process, executorService);
    }
  }
  
  public void destroy()
  {
    this.restart = false;
    executorService.execute(new Runnable()
    {
      public void run()
      {
        try
        {
          stop();
        }
        catch (Throwable t)
        {
          
        }
      }
    });
  }
  
  private static boolean forceKillProcessID(long pid)
  {
    try
    {
      if (pid < 0)
      {
        return false;
      }
      if (VTReflectionUtils.detectWindows())
      {
        VTMainNativeUtils.executeRuntime("taskkill", "/f", "/PID", String.valueOf(pid));
      }
      else
      {
        VTMainNativeUtils.executeRuntime("kill", "-9", String.valueOf(pid));
      }
      return true;
    }
    catch (Throwable t)
    {
      
    }
    return false;
  }
  
  private static long getProcessID(Process p)
  {
    long result = -1;
    try
    {
      // for windows
      if (p.getClass().getName().equals("java.lang.Win32Process") || p.getClass().getName().equals("java.lang.ProcessImpl"))
      {
        Field f = p.getClass().getDeclaredField("handle");
        f.setAccessible(true);
        long handl = f.getLong(p);
        Kernel32 kernel = Kernel32.INSTANCE;
        WinNT.HANDLE hand = new WinNT.HANDLE();
        hand.setPointer(Pointer.createConstant(handl));
        result = kernel.GetProcessId(hand);
        // f.setAccessible(false);
      }
      // for unix based operating systems
      else if (p.getClass().getName().equals("java.lang.UNIXProcess"))
      {
        Field f = p.getClass().getDeclaredField("pid");
        f.setAccessible(true);
        result = f.getLong(p);
        // f.setAccessible(false);
      }
    }
    catch (Throwable ex)
    {
      result = -1;
    }
    return result;
  }
  
  private static boolean isAlive(Process process)
  {
    if (process == null)
    {
      return false;
    }
    boolean alive = true;
    try
    {
      process.exitValue();
      alive = false;
    }
    catch (Throwable t)
    {
      
    }
    return alive;
  }
  
  private static boolean destroyForcibly(Process process)
  {
    if (processDestroyForciblyMethod == null || processWaitForMethod == null)
    {
      return false;
    }
    try
    {
      Object forced = processDestroyForciblyMethod.invoke(process);
      if (forced != null && forced instanceof Process)
      {
        Process destroyed = (Process) forced;
        Object result = processWaitForMethod.invoke(destroyed, new Object[] {Long.valueOf(1000), TimeUnit.MILLISECONDS});
        if (result instanceof Boolean)
        {
          return (Boolean)result;
        }
      }
    }
    catch (Throwable e)
    {
      
    }
    return false;
  }
  
  private static boolean killProcess(Process process, ExecutorService executorService)
  {
    long pid = getProcessID(process);
    // int seconds = 0;
    // int limit = 30;
    boolean killed = false;
    // int returncode = 0;
    if (process != null)
    {
      if (isAlive(process))
      {
        Future<?> exitThread = executorService.submit(new VTRuntimeProcessExitListener(null, process));
        Thread.yield();
        try
        {
          process.destroy();
        }
        catch (Throwable t)
        {
          
        }
        Thread.yield();
        try
        {
          exitThread.get(4000, TimeUnit.MILLISECONDS);
        }
        catch (Throwable t)
        {
          
        }
        killed = isAlive(process);
      }
      if (!killed)
      {
        Thread.yield();
        killed = destroyForcibly(process);
      }
      if (!killed)
      {
        Thread.yield();
        killed = forceKillProcessID(pid);
      }
    }
    return killed;
  }
}