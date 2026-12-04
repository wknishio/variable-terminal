package org.vash.vate.stream.limit;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.concurrent.atomic.AtomicLong;

import org.vash.vate.engineering.clientside.throttle.NanoThrottle;

public final class VTThrottledOutputStream extends FilterOutputStream
{
  private final NanoThrottle throttler;
  private final AtomicLong transferredBytes;
  private long byteRate;
  
  public VTThrottledOutputStream(final OutputStream out, final NanoThrottle throttler, final AtomicLong transferredBytes)
  {
    super(out);
    this.throttler = throttler;
    this.transferredBytes = transferredBytes;
  }
  
  public final void write(final int b) throws IOException
  {
    long delay = 0;
    out.write(b);
    transferredBytes.addAndGet(1);
    try
    {
      delay = throttler.acquireDelayDuration(1);
      if (delay > 0)
      {
        out.flush();
        throttler.timedWaitNanos(delay, this);
      }
    }
    catch (Throwable t)
    {
      
    }
  }
  
  public final void write(final byte[] b, final int off, final int len) throws IOException
  {
    long delay = 0;
    out.write(b, off, len);
    transferredBytes.addAndGet(len);
    try
    {
      delay = throttler.acquireDelayDuration(len);
      if (delay > 0)
      {
        out.flush();
        throttler.timedWaitNanos(delay, this);
      }
    }
    catch (Throwable t)
    {
      
    }
  }
  
  public final void setRateBytesPerSecond(final long bytesPerSecond)
  {
    throttler.setRate(bytesPerSecond);
    throttler.wakeAllWaitingThreads(this);
  }
  
  public final long getRateBytesPerSecond()
  {
    return (long) throttler.getRate();
  }
  
  public final void close()
  {
    try
    {
      out.close();
    }
    catch (Throwable t)
    {
      
    }
    throttler.setRate(Long.MAX_VALUE);
    throttler.wakeAllWaitingThreads(this);
  }
  
  public final void bypass()
  {
    byteRate = (long) throttler.getRate();
    throttler.setRate(Long.MAX_VALUE);
    throttler.wakeAllWaitingThreads(this);
  }
  
  public final void restore()
  {
    throttler.setRate(byteRate);
  }
}