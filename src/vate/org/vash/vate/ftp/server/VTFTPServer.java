package org.vash.vate.ftp.server;

import java.io.File;
import java.io.IOException;
import java.net.InetAddress;
import java.net.Socket;
import java.util.concurrent.ExecutorService;

import javax.net.ServerSocketFactory;
import javax.net.SocketFactory;
import javax.net.ssl.SSLContext;

import org.vash.vate.VTSystem;
import org.vash.vate.com.guichaguri.minimalftp.FTPServer;
import org.vash.vate.com.guichaguri.minimalftp.api.IFTPListener;
import org.vash.vate.com.guichaguri.minimalftp.api.IUserAuthenticator;

public class VTFTPServer extends FTPServer
{
  protected SocketFactory clientFactory;
  protected ServerSocketFactory serverFactory;
  protected ExecutorService executorService;
  
  public VTFTPServer(IUserAuthenticator<File> auth, SocketFactory clientFactory, ServerSocketFactory serverFactory, ExecutorService executorService)
  {
    super(auth);
    this.clientFactory = clientFactory;
    this.serverFactory = serverFactory;
    this.executorService = executorService;
  }
  
  public InetAddress getAddress()
  {
    return null;
  }
  
  public void runConnection(Socket socket) throws IOException
  {
    VTFTPConnection con = createConnection(socket);
    synchronized(listeners)
    {
      for(IFTPListener listener : listeners)
      {
        listener.onConnected(con);
      }
    }
    synchronized(connections)
    {
      connections.add(con);
    }
    con.run();
  }
  
  public void endConnection() throws IOException
  {
    close();
  }
  
  protected VTFTPConnection createConnection(Socket socket) throws IOException
  {
    return new VTFTPConnection(this, socket, idleTimeout, bufferSize);
  }
  
  public SSLContext getSSLContext()
  {
    if (ssl == null)
    {
      ssl = VTSystem.getUnsafeMTLSContext(false);
    }
    return ssl;
  }
  
  public void setExplicitSSL(boolean explicit)
  {
    if (!explicit)
    {
      ssl = VTSystem.getUnsafeMTLSContext(false);
    }
    super.setExplicitSSL(explicit);
  }
}