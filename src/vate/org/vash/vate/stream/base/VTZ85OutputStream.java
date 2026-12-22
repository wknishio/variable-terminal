package org.vash.vate.stream.base;

import java.io.DataOutputStream;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

import org.vash.vate.sheepy.util.text.Base85.Z85Encoder;

public class VTZ85OutputStream extends FilterOutputStream
{
  private DataOutputStream output;
  private byte[] encodedBuffer;
  private Z85Encoder encoder = new Z85Encoder();
  
  public VTZ85OutputStream(OutputStream out)
  {
    super(out);
    this.output = new DataOutputStream(out);
  }
  
  public void write(byte[] buf, int off, int len) throws IOException
  {
    int encodedLength = len + (len >> 2);
    if (encodedBuffer == null || encodedBuffer.length < encodedLength)
    {
      encodedBuffer = new byte[encodedLength];
    }
    encoder.encode(buf, off, len, encodedBuffer, 0);
    output.write(encodedBuffer, 0, encodedLength);
  }
  
  public void write(byte[] buf) throws IOException
  {
    write(buf, 0, buf.length);
  }
}