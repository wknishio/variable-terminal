package org.vash.vate.tls;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigInteger;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.UnknownHostException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.Principal;
import java.security.PrivateKey;
import java.security.SecureRandom;
import java.security.cert.Certificate;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.ECGenParameterSpec;
import java.util.ArrayList;
import java.util.Date;

import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.KeyManager;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLServerSocketFactory;
import javax.net.ssl.SSLSession;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509KeyManager;
import javax.net.ssl.X509TrustManager;

import org.vash.vate.org.bouncycastle.asn1.x500.X500Name;
import org.vash.vate.org.bouncycastle.asn1.x500.X500NameBuilder;
import org.vash.vate.org.bouncycastle.asn1.x500.style.BCStyle;
import org.vash.vate.org.bouncycastle.asn1.x509.AlgorithmIdentifier;
import org.vash.vate.org.bouncycastle.asn1.x509.BasicConstraints;
import org.vash.vate.org.bouncycastle.asn1.x509.ExtendedKeyUsage;
import org.vash.vate.org.bouncycastle.asn1.x509.Extension;
import org.vash.vate.org.bouncycastle.asn1.x509.GeneralName;
import org.vash.vate.org.bouncycastle.asn1.x509.GeneralNames;
import org.vash.vate.org.bouncycastle.asn1.x509.KeyPurposeId;
import org.vash.vate.org.bouncycastle.cert.X509v3CertificateBuilder;
import org.vash.vate.org.bouncycastle.cert.bc.BcX509v3CertificateBuilder;
import org.vash.vate.org.bouncycastle.crypto.params.AsymmetricKeyParameter;
import org.vash.vate.org.bouncycastle.crypto.util.PrivateKeyFactory;
import org.vash.vate.org.bouncycastle.crypto.util.PublicKeyFactory;
import org.vash.vate.org.bouncycastle.operator.ContentSigner;
import org.vash.vate.org.bouncycastle.operator.DefaultDigestAlgorithmIdentifierFinder;
import org.vash.vate.org.bouncycastle.operator.DefaultSignatureAlgorithmIdentifierFinder;
import org.vash.vate.org.bouncycastle.operator.bc.BcDSAContentSignerBuilder;
import org.vash.vate.org.bouncycastle.operator.bc.BcECContentSignerBuilder;
import org.vash.vate.org.bouncycastle.operator.bc.BcRSAContentSignerBuilder;
import org.vash.vate.reflection.VTReflectionUtils;

public class VTTLSUtilities
{
  public static void allowUnsafeTLSSettings()
  {
    try
    {
      java.security.Security.setProperty("jdk.certpath.disabledAlgorithms", "");
    }
    catch (Throwable t)
    {
      
    }
    try
    {
      java.security.Security.setProperty("jdk.tls.disabledAlgorithms", "");
    }
    catch (Throwable t)
    {
      
    }
    try
    {
      java.security.Security.setProperty("jdk.crypto.disabledAlgorithms", "");
    }
    catch (Throwable t)
    {
      
    }
    try
    {
      java.security.Security.setProperty("jdk.security.legacyAlgorithms", "");
    }
    catch (Throwable t)
    {
      
    }
    try
    {
      java.security.Security.setProperty("jdk.tls.legacyAlgorithms", "");
    }
    catch (Throwable t)
    {
      
    }
  }
  
  private static class OverlyOptimisticHostnameVerifier implements HostnameVerifier
  {
    public boolean verify(String hostname, SSLSession session)
    {
      if (hostname != null && session != null)
      {
        return hostname.length() >= 0 && session.getProtocol().length() >= 0;
      }
      return false;
    }
  }
  
  @SuppressWarnings("all")
  private static class OverlyOptimisticTrustManager implements X509TrustManager
  {
    public X509Certificate[] getAcceptedIssuers()
    {
      return new X509Certificate[] {};
    }
    
    public void checkServerTrusted(X509Certificate[] certs, String authType) throws CertificateException
    {
      if (certs != null && authType != null)
      {
        if (certs[0] != null)
        {
          if (certs[0].getSubjectX500Principal().getName().length() >= 0)
          {
            return;
          }
        }
      }
      throw new CertificateException();
    }
    
    public void checkClientTrusted(X509Certificate[] certs, String authType) throws CertificateException
    {
      if (certs != null && authType != null)
      {
        if (certs[0] != null)
        {
          if (certs[0].getSubjectX500Principal().getName().length() >= 0)
          {
            return;
          }
        }
      }
      throw new CertificateException();
    }
  }
  
  @SuppressWarnings("all")
  private static class OverlyOptimisticKeyManager implements X509KeyManager
  {
    public String chooseClientAlias(String[] arg0, Principal[] arg1, Socket arg2)
    {
      return "";
    }
    
    public String chooseServerAlias(String arg0, Principal[] arg1, Socket arg2)
    {
      return "";
    }
    
    public X509Certificate[] getCertificateChain(String arg0)
    {
      return new X509Certificate[] {};
    }
    
    public String[] getClientAliases(String arg0, Principal[] arg1)
    {
      return new String[] {};
    }
    
    public PrivateKey getPrivateKey(String arg0)
    {
      return null;
    }
    
    public String[] getServerAliases(String arg0, Principal[] arg1)
    {
      return new String[] {};
    }
  }
  
  private static class AdjustedTLSSocketFactory extends SSLSocketFactory
  {
    private SSLSocketFactory delegated;
    
    public AdjustedTLSSocketFactory(SSLSocketFactory original)
    {
      delegated = original;
    }
    
    public Socket createSocket(Socket socket, String host, int port, boolean autoClose) throws IOException
    {
      return filterProtocols(delegated.createSocket(socket, host, port, autoClose));
    }
    
    public String[] getDefaultCipherSuites()
    {
      return delegated.getDefaultCipherSuites();
    }
    
    public String[] getSupportedCipherSuites()
    {
      return delegated.getSupportedCipherSuites();
    }
    
    public Socket createSocket(String host, int port) throws IOException, UnknownHostException
    {
      return filterProtocols(delegated.createSocket(host, port));
    }
    
    public Socket createSocket(InetAddress host, int port) throws IOException
    {
      return filterProtocols(delegated.createSocket(host, port));
    }
    
    public Socket createSocket(String host, int port, InetAddress localHost, int localPort) throws IOException, UnknownHostException
    {
      return filterProtocols(delegated.createSocket(host, port, localHost, localPort));
    }
    
    public Socket createSocket(InetAddress host, int port, InetAddress localHost, int localPort) throws IOException
    {
      return filterProtocols(delegated.createSocket(host, port, localHost, localPort));
    }
    
    private Socket filterProtocols(Socket socket)
    {
      if (socket instanceof SSLSocket)
      {
        SSLSocket tlsSocket = (SSLSocket) socket;
        adjustTLSProtocols(tlsSocket, true);
      }
      return socket;
    }
  }
  
  private static class AdjustedTLSServerSocketFactory extends SSLServerSocketFactory
  {
    private SSLServerSocketFactory delegated;
    
    public AdjustedTLSServerSocketFactory(SSLServerSocketFactory original)
    {
      delegated = original;
    }
    
    public String[] getDefaultCipherSuites()
    {
      return delegated.getDefaultCipherSuites();
    }
    
    public String[] getSupportedCipherSuites()
    {
      return delegated.getSupportedCipherSuites();
    }
    
    public ServerSocket createServerSocket() throws IOException
    {
      return filterProtocols(delegated.createServerSocket());
    }
    
    public ServerSocket createServerSocket(int port) throws IOException
    {
      return filterProtocols(delegated.createServerSocket(port));
    }
    
    public ServerSocket createServerSocket(int port, int backlog) throws IOException
    {
      return filterProtocols(delegated.createServerSocket(port, backlog));
    }
    
    public ServerSocket createServerSocket(int port, int backlog, InetAddress ifAddress) throws IOException
    {
      return filterProtocols(delegated.createServerSocket(port, backlog, ifAddress));
    }
    
    private ServerSocket filterProtocols(ServerSocket socket)
    {
      if (socket instanceof SSLServerSocket)
      {
        SSLServerSocket tlsSocket = (SSLServerSocket) socket;
        adjustTLSProtocols(tlsSocket, false);
      }
      return socket;
    }
  }
  
  public static boolean supportsAtLeastJDK6()
  {
    return VTReflectionUtils.getJavaVersion() >= 6;
  }
  
  public static boolean supportsAtLeastJDK7()
  {
    return VTReflectionUtils.getJavaVersion() >= 7;
  }
  
  public static boolean supportsAtLeastJDK8()
  {
    return VTReflectionUtils.getJavaVersion() >= 8;
  }
  
  public static KeyPair createKeyPair(String algorithm, int keySizeBits, String parameterSpec)
  {
    try
    {
      KeyPairGenerator keyGen = null;
      if (keySizeBits <= 1024)
      {
        keySizeBits = 1024;
      }
      if (!supportsAtLeastJDK6())
      {
        //JDK 5 capabilities
        if (algorithm.equalsIgnoreCase("DSA"))
        {
          keyGen = KeyPairGenerator.getInstance(algorithm);
          keyGen.initialize(Math.min(keySizeBits, 1024));
        }
        else
        {
          keyGen = KeyPairGenerator.getInstance("RSA");
          keyGen.initialize(Math.min(keySizeBits, 2048));
        }
      }
      else if (!supportsAtLeastJDK7())
      {
        //JDK 6 capabilities
        if (algorithm.equalsIgnoreCase("DSA"))
        {
          keyGen = KeyPairGenerator.getInstance(algorithm);
          keyGen.initialize(Math.min(keySizeBits, 1024));
        }
        else
        {
          keyGen = KeyPairGenerator.getInstance("RSA");
          keyGen.initialize(Math.min(keySizeBits, 4096));
        }
      }
      else if (!supportsAtLeastJDK8())
      {
        //JDK 7 capabilities
        if (algorithm.equalsIgnoreCase("EC"))
        {
          keyGen = KeyPairGenerator.getInstance(algorithm);
          ECGenParameterSpec ecSpec = new ECGenParameterSpec(parameterSpec);
          keyGen.initialize(ecSpec);
        }
        else if (algorithm.equalsIgnoreCase("DSA"))
        {
          keyGen = KeyPairGenerator.getInstance(algorithm);
          keyGen.initialize(Math.min(keySizeBits, 1024));
        }
        else
        {
          keyGen = KeyPairGenerator.getInstance("RSA");
          keyGen.initialize(Math.min(keySizeBits, 4096));
        }
      }
      else
      {
        //JDK 8+ capabilities
        if (algorithm.equalsIgnoreCase("EC"))
        {
          keyGen = KeyPairGenerator.getInstance(algorithm);
          ECGenParameterSpec ecSpec = new ECGenParameterSpec(parameterSpec);
          keyGen.initialize(ecSpec);
        }
        else if (algorithm.equalsIgnoreCase("DSA"))
        {
          keyGen = KeyPairGenerator.getInstance(algorithm);
          keyGen.initialize(Math.min(keySizeBits, 2048));
        }
        else
        {
          keyGen = KeyPairGenerator.getInstance("RSA");
          keyGen.initialize(Math.min(keySizeBits, 4096));
        }
      }
      KeyPair keyPair = keyGen.generateKeyPair();
      return keyPair;
    }
    catch (Throwable t)
    {
      //t.printStackTrace();
    }
    return null;
  }
  
  public static byte[] createSelfSignedTLSCertificateEncodedData(KeyPair keyPair, boolean client)
  {
    try
    {
      String keyAlgorithm = keyPair.getPublic().getAlgorithm();
      
      String commonName = "localhost";
      String dnsName = "localhost";
      
      AsymmetricKeyParameter publicKey = PublicKeyFactory.createKey(keyPair.getPublic().getEncoded());
      AsymmetricKeyParameter privateKey = PrivateKeyFactory.createKey(keyPair.getPrivate().getEncoded());
      
      X500Name dnName = new X500NameBuilder(BCStyle.INSTANCE).addRDN(BCStyle.CN, commonName).build();
      
      long now = System.currentTimeMillis();
      Date validityStartDate = new Date(now - (60L * 24 * 60 * 60 * 1000));
      Date validityEndDate = new Date(now + (120L * 24 * 60 * 60 * 1000));
      
      BigInteger serialNumber = new BigInteger(128, new SecureRandom());
      
      X509v3CertificateBuilder certBuilder = new BcX509v3CertificateBuilder(dnName, serialNumber, validityStartDate, validityEndDate, dnName, publicKey);
      certBuilder.addExtension(Extension.basicConstraints, true, new BasicConstraints(false));
      
      GeneralNames subjectAltNames = new GeneralNames(new GeneralName[] {new GeneralName(GeneralName.dNSName, dnsName), new GeneralName(GeneralName.iPAddress, "127.0.0.1"), new GeneralName(GeneralName.iPAddress, "::1")});
      certBuilder.addExtension(Extension.subjectAlternativeName, false, subjectAltNames);
      
      if (client)
      {
        ExtendedKeyUsage extendedKeyUsageAuth = new ExtendedKeyUsage(KeyPurposeId.id_kp_clientAuth);
        certBuilder.addExtension(Extension.extendedKeyUsage, false, extendedKeyUsageAuth);
      }
      else
      {
        ExtendedKeyUsage extendedKeyUsageAuth = new ExtendedKeyUsage(KeyPurposeId.id_kp_serverAuth);
        certBuilder.addExtension(Extension.extendedKeyUsage, false, extendedKeyUsageAuth);
      }
      
      String signatureAlgorithm = null;
      
      if (keyAlgorithm.equalsIgnoreCase("EC"))
      {
        signatureAlgorithm = "SHA256withECDSA";
      }
      else if (keyAlgorithm.equalsIgnoreCase("DSA"))
      {
        if (supportsAtLeastJDK7())
        {
          signatureAlgorithm = "SHA256withDSA";
        }
        else
        {
          signatureAlgorithm = "SHA1withDSA";
        }
      }
      else
      {
        signatureAlgorithm = "SHA256withRSA";
      }
      
      AlgorithmIdentifier sigAlgId = new DefaultSignatureAlgorithmIdentifierFinder().find(signatureAlgorithm);
      AlgorithmIdentifier digAlgId = new DefaultDigestAlgorithmIdentifierFinder().find(sigAlgId);
      
      ContentSigner signer = null;
      
      if (keyAlgorithm.equalsIgnoreCase("EC"))
      {
        signer = new BcECContentSignerBuilder(sigAlgId, digAlgId).build(privateKey);
      }
      else if (keyAlgorithm.equalsIgnoreCase("DSA"))
      {
        signer = new BcDSAContentSignerBuilder(sigAlgId, digAlgId).build(privateKey);
      }
      else
      {
        signer = new BcRSAContentSignerBuilder(sigAlgId, digAlgId).build(privateKey);
      }
      
      return certBuilder.build(signer).getEncoded();
    }
    catch (Throwable t)
    {
      //t.printStackTrace();
    }
    return null;
  }
  
  public static HostnameVerifier createUnsafeHostnameVerifier()
  {
    return new OverlyOptimisticHostnameVerifier();
  }
  
  public static SSLContext createUnsafeTLSContext()
  {
    try
    {
      TrustManager[] trustAnything = new TrustManager[] {new OverlyOptimisticTrustManager()};
      SSLContext unsafeTLSContext = SSLContext.getInstance("TLS");
      unsafeTLSContext.init(null, trustAnything, new SecureRandom());
      return unsafeTLSContext;
    }
    catch (Throwable t)
    {
      //t.printStackTrace();
    }
    return null;
  }
  
  public static SSLContext createUnsafeMTLSContext(PrivateKey privateKey, byte[] certificateData)
  {
    try
    {
      TrustManager[] trustAnything = new TrustManager[] {new OverlyOptimisticTrustManager()};
      KeyManager[] keyManagers = null;
      if (privateKey != null && certificateData != null)
      {
        Certificate certificate = CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(certificateData));
        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        keyStore.load(null, "password".toCharArray());
        keyStore.setKeyEntry("entry", privateKey, "password".toCharArray(), new Certificate[] {certificate});
        KeyManagerFactory keyManagerFactory = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        keyManagerFactory.init(keyStore, "password".toCharArray());
        keyManagers = keyManagerFactory.getKeyManagers();
      }
      SSLContext unsafeTLSContext = SSLContext.getInstance("TLS");
      unsafeTLSContext.init(keyManagers, trustAnything, new SecureRandom());
      return unsafeTLSContext;
    }
    catch (Throwable t)
    {
      //t.printStackTrace();
    }
    return null;
  }
  
  public static SSLContext createUnsafeMTLSContext(KeyPair keyPair, byte[] certificateData)
  {
    try
    {
      PrivateKey privateKey = keyPair.getPrivate();
      TrustManager[] trustAnything = new TrustManager[] {new OverlyOptimisticTrustManager()};
      KeyManager[] keyManagers = null;
      if (privateKey != null && certificateData != null)
      {
        Certificate certificate = CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(certificateData));
        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        keyStore.load(null, "password".toCharArray());
        keyStore.setKeyEntry("entry", privateKey, "password".toCharArray(), new Certificate[] {certificate});
        KeyManagerFactory keyManagerFactory = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        keyManagerFactory.init(keyStore, "password".toCharArray());
        keyManagers = keyManagerFactory.getKeyManagers();
      }
      SSLContext unsafeTLSContext = SSLContext.getInstance("TLS");
      unsafeTLSContext.init(keyManagers, trustAnything, new SecureRandom());
      return unsafeTLSContext;
    }
    catch (Throwable t)
    {
      //t.printStackTrace();
    }
    return null;
  }
  
  public static SSLContext createUnsafeMTLSContext(String algorithm, int keySizeBits, String parameterSpec, boolean client)
  {
    try
    {
      KeyPair keyPair = createKeyPair(algorithm, keySizeBits, parameterSpec);
      if (keyPair != null)
      {
        return createUnsafeMTLSContext(keyPair.getPrivate(), createSelfSignedTLSCertificateEncodedData(keyPair, client));
      }
      else
      {
        return createUnsafeTLSContext();
      }
    }
    catch (Throwable t)
    {
      //t.printStackTrace();
    }
    return null;
  }
  
  public static SSLSocketFactory createUnsafeTLSSocketFactory()
  {
    return new AdjustedTLSSocketFactory(createUnsafeTLSContext().getSocketFactory());
  }
  
  public static SSLSocketFactory createTLSSocketFactory(SSLContext context)
  {
    return new AdjustedTLSSocketFactory(context.getSocketFactory());
  }
  
  public static SSLServerSocketFactory createTLSServerSocketFactory(SSLContext context)
  {
    return new AdjustedTLSServerSocketFactory(context.getServerSocketFactory());
  }
  
  public static SSLSocket createTLSSocket(Socket socket, String host, int port, boolean client, boolean autoClose, SSLContext context)
  {
    try
    {
      return createTLSSocket(socket, host, port, client, autoClose, context.getSocketFactory());
    }
    catch (Throwable t)
    {
      //t.printStackTrace();
    }
    return null;
  }
  
  public static SSLSocket createTLSSocket(Socket socket, String host, int port, boolean client, boolean autoClose, SSLSocketFactory factory)
  {
    try
    {
      SSLSocket tlsSocket = (SSLSocket) factory.createSocket(socket, host, port, autoClose);
      tlsSocket.setUseClientMode(client);
      adjustTLSProtocols(tlsSocket, client);
      return tlsSocket;
    }
    catch (Throwable t)
    {
      //t.printStackTrace();
    }
    return null;
  }
  
  public static void adjustTLSProtocols(SSLSocket tlsSocket, boolean client)
  {
    tlsSocket.setUseClientMode(client);
    String[] currentProtocols = tlsSocket.getEnabledProtocols();
    ArrayList<String> allowedProtocols = new ArrayList<String>();
    if (client)
    {
      for (String protocol : currentProtocols)
      {
        if (!"SSLv2Hello".equalsIgnoreCase(protocol) && !"SSLv3".equalsIgnoreCase(protocol))
        {
          allowedProtocols.add(protocol);
        }
      }
      if (supportsAtLeastJDK7() && !supportsAtLeastJDK8())
      {
        if (!allowedProtocols.contains("TLSv1.2"))
        {
          allowedProtocols.add("TLSv1.2");
        }
      }
    }
    else
    {
      for (String protocol : currentProtocols)
      {
        if (!"SSLv3".equalsIgnoreCase(protocol))
        {
          allowedProtocols.add(protocol);
        }
      }
    }
    try
    {
      tlsSocket.setEnabledProtocols(allowedProtocols.toArray(new String[] {}));
    }
    catch (Throwable t)
    {
      allowedProtocols.remove("TLSv1.2");
      try
      {
        tlsSocket.setEnabledProtocols(allowedProtocols.toArray(new String[] {}));
      }
      catch (Throwable e)
      {
        
      }
    }
  }
  
  public static void adjustTLSProtocols(SSLServerSocket tlsSocket, boolean client)
  {
    tlsSocket.setUseClientMode(client);
    String[] currentProtocols = tlsSocket.getEnabledProtocols();
    ArrayList<String> allowedProtocols = new ArrayList<String>();
    if (client)
    {
      for (String protocol : currentProtocols)
      {
        if (!"SSLv2Hello".equalsIgnoreCase(protocol) && !"SSLv3".equalsIgnoreCase(protocol))
        {
          allowedProtocols.add(protocol);
        }
      }
      if (supportsAtLeastJDK7() && !supportsAtLeastJDK8())
      {
        if (!allowedProtocols.contains("TLSv1.2"))
        {
          allowedProtocols.add("TLSv1.2");
        }
      }
    }
    else
    {
      for (String protocol : currentProtocols)
      {
        if (!"SSLv3".equalsIgnoreCase(protocol))
        {
          allowedProtocols.add(protocol);
        }
      }
    }
    try
    {
      tlsSocket.setEnabledProtocols(allowedProtocols.toArray(new String[] {}));
    }
    catch (Throwable t)
    {
      allowedProtocols.remove("TLSv1.2");
      try
      {
        tlsSocket.setEnabledProtocols(allowedProtocols.toArray(new String[] {}));
      }
      catch (Throwable e)
      {
        
      }
    }
  }
}