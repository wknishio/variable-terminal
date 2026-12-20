package org.vash.vate.proxy.server;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PushbackInputStream;
import java.net.Socket;
import java.util.Collection;
import java.util.Random;
import java.util.concurrent.ExecutorService;

import javax.net.ssl.SSLSocket;

import org.vash.vate.VTSystem;
import org.vash.vate.net.sourceforge.jsocks.socks.server.ServerAuthenticator;
import org.vash.vate.net.sourceforge.jsocks.socks.server.ServerAuthenticatorNone;
import org.vash.vate.net.sourceforge.jsocks.socks.server.UserPasswordAuthenticator;
import org.vash.vate.net.sourceforge.jsocks.socks.server.UserValidation;
import org.vash.vate.proxy.client.VTProxy;
import org.vash.vate.socket.VTCloseableSocket;
import org.vash.vate.tls.VTTLSUtilities;

public class VTSocksHttpProxyAuthenticatorUsernamePassword extends UserPasswordAuthenticator
{
  private VTProxy connect_proxy;
  private String bind;
  private int connectTimeout;
  private int dataTimeout;
  private ExecutorService executorService;
  private final Collection<String> nonces;
  private final Random random;
  
  public VTSocksHttpProxyAuthenticatorUsernamePassword(UserValidation validator, Collection<String> nonces, Random random, ExecutorService executorService, String bind, int connectTimeout, int dataTimeout, VTProxy proxy)
  {
    super(validator);
    this.nonces = nonces;
    this.random = random;
    this.executorService = executorService;
    this.bind = bind;
    this.connectTimeout = connectTimeout;
    this.dataTimeout = dataTimeout;
    this.connect_proxy = proxy;
  }
  
  public ServerAuthenticator startSession(Socket socket) throws IOException
  {
    boolean digest = true;
    boolean tls = socket instanceof SSLSocket;
    if (tls)
    {
      digest = false;
    }
    InputStream socketInputStream = socket.getInputStream();
    PushbackInputStream input = null;
    if (socketInputStream instanceof PushbackInputStream)
    {
      input = (PushbackInputStream) socketInputStream;
    }
    else
    {
      input = new PushbackInputStream(socketInputStream);
    }
    OutputStream output = socket.getOutputStream();
    int version = input.read();
    if ((version == 0x16) || ((version & 0x80) == 0x80))
    {
      //tls handshake detected
      input.unread(version);
      SSLSocket tlsSocket = VTTLSUtilities.createTLSSocket(new VTCloseableSocket(socket, input, null), "null", 1, false, false, VTSystem.getUnsafeMTLSContext(false));
      input = new PushbackInputStream(tlsSocket.getInputStream());
      output = tlsSocket.getOutputStream();
      version = input.read();
      digest = false;
    }
    if (version != 5)
    {
      if (version != -1)
      {
        input.unread(version);
        //fallback to use http proxy instead
        VTNanoHTTPDProxySession httpProxy = new VTNanoHTTPDProxySession(new VTCloseableSocket(socket, input, output), nonces, random, executorService, digest, validator.getUsernames(), validator.getPasswords(), bind, connectTimeout, dataTimeout, connect_proxy);
        try
        {
          httpProxy.run();
        }
        catch (Throwable t)
        {
          //t.printStackTrace();
        }
      }
      return null;
    }
    if (!selectSocks5Authentication(input, output, METHOD_ID))
    {
      return null;
    }
    if (!doUserPasswordAuthentication(socket, input, output))
    {
      return null;
    }
    return new ServerAuthenticatorNone(input, output);
  }
}