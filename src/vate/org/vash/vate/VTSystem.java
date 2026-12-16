package org.vash.vate;

import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CharsetEncoder;
import java.nio.charset.CodingErrorAction;
import java.security.KeyPair;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

import javax.net.ssl.SSLContext;

import org.vash.vate.graphics.VTGraphicsSystem;
import org.vash.vate.help.VTHelpManager;
import org.vash.vate.io.airlift.compress.zstd.ZstdUtil;
import org.vash.vate.net.jpountz.lz4.LZ4Utils;
import org.vash.vate.tls.VTTLSUtilities;

public class VTSystem
{
  public static final int VT_MAJOR_VERSION = 1;
  public static final int VT_MINOR_VERSION = 4;
  public static final int VT_REVISION_VERSION = 2;
  
  public static final int VT_PACKET_HEADER_SIZE_BYTES = 24;
  public static final int VT_PACKET_DATA_SIZE_BYTES = 1024 * 8;
  public static final int VT_PACKET_TOTAL_SIZE_BYTES = VT_PACKET_HEADER_SIZE_BYTES + 16 + Math.max(ZstdUtil.maxCompressedLength(VT_PACKET_DATA_SIZE_BYTES), LZ4Utils.maxCompressedLength(VT_PACKET_DATA_SIZE_BYTES));
  
  public static final int VT_CONNECTION_INPUT_BUFFER_SIZE_BYTES = 1024 * 1024 * 4;
  public static final int VT_CONNECTION_OUTPUT_BUFFER_SIZE_BYTES = 1024 * 1024 * 2;
  public static final int VT_CHANNEL_BUFFER_SIZE_BYTES = 1024 * 256;
  public static final int VT_STANDARD_BUFFER_SIZE_BYTES = 1024 * 256;
  public static final int VT_COMPRESSION_BUFFER_SIZE_BYTES = 1024 * 256;
  public static final int VT_FILE_BUFFER_SIZE_BYTES = 1024 * 1024;
  
  public static final int VT_SECURITY_DIGEST_SIZE_BYTES = 64;
  public static final int VT_SECURITY_SEED_SIZE_BYTES = VT_SECURITY_DIGEST_SIZE_BYTES << 1;
  
  public static final int VT_CONNECT_TIMEOUT_MILLISECONDS = 60000;
  public static final int VT_ACCEPT_TIMEOUT_MILLISECONDS = 60000;
  public static final int VT_PING_LIMIT_MILLISECONDS = 60000;
  public static final int VT_PING_INTERVAL_MILLISECONDS = 15000;
  public static final int VT_RECONNECT_TIMEOUT_MILLISECONDS = 300000;
  public static final int VT_DAEMON_RECONNECT_TIMEOUT_MILLISECONDS = 3750;
  
  public static final int VT_MULTIPLEXED_CHANNEL_TYPE_PIPE_BUFFERED = 0;
  public static final int VT_MULTIPLEXED_CHANNEL_TYPE_PIPE_DIRECT = 1;
  public static final int VT_MULTIPLEXED_CHANNEL_TYPE_RATE_THROTTLEABLE = 0 << 1;
  public static final int VT_MULTIPLEXED_CHANNEL_TYPE_RATE_UNLIMITED = 1 << 1;
  public static final int VT_MULTIPLEXED_CHANNEL_TYPE_COMPRESSION_DISABLED = 0 << 2;
  public static final int VT_MULTIPLEXED_CHANNEL_TYPE_COMPRESSION_ENABLED = 1 << 2;
  public static final int VT_MULTIPLEXED_CHANNEL_TYPE_COMPRESSION_QUICK = 0 << 3;
  public static final int VT_MULTIPLEXED_CHANNEL_TYPE_COMPRESSION_HEAVY = 1 << 3;
  
  public static final int VT_CHANNEL_TYPE_COMPRESSION_DISABLED = VTSystem.VT_MULTIPLEXED_CHANNEL_TYPE_PIPE_DIRECT;
  public static final int VT_CHANNEL_TYPE_COMPRESSION_QUICK = VTSystem.VT_MULTIPLEXED_CHANNEL_TYPE_PIPE_DIRECT | VTSystem.VT_MULTIPLEXED_CHANNEL_TYPE_COMPRESSION_ENABLED | VTSystem.VT_MULTIPLEXED_CHANNEL_TYPE_COMPRESSION_QUICK;
  public static final int VT_CHANNEL_TYPE_COMPRESSION_HEAVY = VTSystem.VT_MULTIPLEXED_CHANNEL_TYPE_PIPE_DIRECT | VTSystem.VT_MULTIPLEXED_CHANNEL_TYPE_COMPRESSION_ENABLED | VTSystem.VT_MULTIPLEXED_CHANNEL_TYPE_COMPRESSION_HEAVY;
  
  public static final int VT_CONNECTION_ENCRYPTION_NONE = 0;
  public static final int VT_CONNECTION_ENCRYPTION_SALSA = 1;
  public static final int VT_CONNECTION_ENCRYPTION_GRAIN = 2;
  public static final int VT_CONNECTION_ENCRYPTION_RABBIT = 3;
  public static final int VT_CONNECTION_ENCRYPTION_ZUC = 4;
  
  public static final int VT_FILE_TRANSFER_STATUS_INEXISTENT = 0;
  public static final int VT_FILE_TRANSFER_STATUS_NORMAL = 1;
  public static final int VT_FILE_TRANSFER_STATUS_DIRECTORY = 2;
  public static final int VT_FILE_TRANSFER_STATUS_ANOTHER = 3;
  public static final int VT_FILE_TRANSFER_STATUS_ERROR = 4;
  public static final int VT_FILE_TRANSFER_ACCESS_DENIED = 5;
  public static final int VT_FILE_TRANSFER_ACCESS_READ_ONLY = 6;
  public static final int VT_FILE_TRANSFER_ACCESS_WRITE_ONLY = 7;
  public static final int VT_FILE_TRANSFER_ACCESS_READ_AND_WRITE = 8;
  public static final int VT_FILE_TRANSFER_ACCESS_ERROR = 9;
  
  public static final int VT_GRAPHICS_LINK_SESSION_STARTED = 0;
  public static final int VT_GRAPHICS_LINK_SESSION_UNSTARTED = 1;
  public static final int VT_GRAPHICS_LINK_SESSION_FINISHED = 2;
  public static final int VT_GRAPHICS_LINK_IMAGE_CUSTOM_REFRESH_FRAME = 3;
  public static final int VT_GRAPHICS_LINK_IMAGE_CUSTOM_DIFFERENTIAL_FRAME = 4;
  public static final int VT_GRAPHICS_LINK_IMAGE_REFRESH_REQUEST = 5;
  public static final int VT_GRAPHICS_LINK_IMAGE_CLEAR_REQUEST = 6;
  public static final int VT_GRAPHICS_LINK_MOUSE_INPUT_MOVE = 7;
  public static final int VT_GRAPHICS_LINK_MOUSE_INPUT_KEY_DOWN = 8;
  public static final int VT_GRAPHICS_LINK_MOUSE_INPUT_KEY_UP = 9;
  public static final int VT_GRAPHICS_LINK_MOUSE_INPUT_WHEEL = 10;
  public static final int VT_GRAPHICS_LINK_KEYBOARD_INPUT_KEY_DOWN = 11;
  public static final int VT_GRAPHICS_LINK_KEYBOARD_INPUT_KEY_UP = 12;
  public static final int VT_GRAPHICS_LINK_KEYBOARD_LOCK_KEY_STATE_ON = 13;
  public static final int VT_GRAPHICS_LINK_KEYBOARD_LOCK_KEY_STATE_OFF = 14;
  public static final int VT_GRAPHICS_LINK_ANY_INPUT_RELEASE_ALL_PRESSED_KEYS = 15;
  public static final int VT_GRAPHICS_LINK_IMAGE_COLOR_QUALITY_216 = 16;
  public static final int VT_GRAPHICS_LINK_IMAGE_COLOR_QUALITY_32768 = 17;
  public static final int VT_GRAPHICS_LINK_IMAGE_REFRESH_MODE_INTERRUPTED = 18;
  public static final int VT_GRAPHICS_LINK_IMAGE_REFRESH_MODE_ASYNCHRONOUS = 19;
  public static final int VT_GRAPHICS_LINK_IMAGE_REFRESH_MODE_SYNCHRONOUS = 20;
  public static final int VT_GRAPHICS_LINK_IMAGE_DRAW_POINTER_ON = 21;
  public static final int VT_GRAPHICS_LINK_IMAGE_DRAW_POINTER_OFF = 22;
  public static final int VT_GRAPHICS_LINK_IMAGE_CAPTURE_INTERVAL_CHANGE = 23;
  public static final int VT_GRAPHICS_LINK_IMAGE_REMOTE_INTERFACE_AREA_CHANGE = 24;
  public static final int VT_GRAPHICS_LINK_CLIPBOARD_TRANSFER_SEND_REQUEST = 25;
  public static final int VT_GRAPHICS_LINK_CLIPBOARD_TRANSFER_RECEIVE_REQUEST = 26;
  public static final int VT_GRAPHICS_LINK_CLIPBOARD_TRANSFER_CANCEL_REQUEST = 27;
  public static final int VT_GRAPHICS_LINK_CLIPBOARD_TRANSFER_STARTABLE = 28;
  public static final int VT_GRAPHICS_LINK_CLIPBOARD_TRANSFER_UNSTARTABLE = 29;
  public static final int VT_GRAPHICS_LINK_CLIPBOARD_TRANSFER_TYPE_EMPTY = 30;
  public static final int VT_GRAPHICS_LINK_CLIPBOARD_TRANSFER_TYPE_TEXT = 31;
  public static final int VT_GRAPHICS_LINK_CLIPBOARD_TRANSFER_TYPE_IMAGE = 32;
  public static final int VT_GRAPHICS_LINK_CLIPBOARD_TRANSFER_TYPE_UNSUPPORTED = 33;
  public static final int VT_GRAPHICS_LINK_CLIPBOARD_CLEAR_REQUEST = 34;
  public static final int VT_GRAPHICS_LINK_IMAGE_CAPTURE_MODE_SCALED_VIEWPORT = 35;
  public static final int VT_GRAPHICS_LINK_IMAGE_CAPTURE_MODE_SCALED_ENTIRE = 36;
  public static final int VT_GRAPHICS_LINK_IMAGE_CAPTURE_MODE_ADJUSTED_KEEP_RATIO = 37;
  public static final int VT_GRAPHICS_LINK_IMAGE_CAPTURE_MODE_ADJUSTED_IGNORE_RATIO = 38;
  public static final int VT_GRAPHICS_LINK_IMAGE_CAPTURE_AREA_CHANGE = 39;
  public static final int VT_GRAPHICS_LINK_IMAGE_REFRESH_NOT_NEEDED = 40;
  public static final int VT_GRAPHICS_LINK_IMAGE_SELECT_DEVICE_DEFAULT = 41;
  public static final int VT_GRAPHICS_LINK_IMAGE_SELECT_DEVICE_NEXT = 42;
  public static final int VT_GRAPHICS_LINK_IMAGE_STANDARD_REFRESH_FRAME = 43;
  public static final int VT_GRAPHICS_LINK_IMAGE_STANDARD_DIFFERENTIAL_FRAME = 44;
  public static final int VT_GRAPHICS_LINK_IMAGE_ENCODING_FORMAT_ZSD = 45;
  public static final int VT_GRAPHICS_LINK_IMAGE_ENCODING_FORMAT_PNG = 46;
  public static final int VT_GRAPHICS_LINK_IMAGE_ENCODING_FORMAT_JPG = 47;
  public static final int VT_GRAPHICS_LINK_IMAGE_COLOR_QUALITY_16777216 = 48;
  public static final int VT_GRAPHICS_LINK_IMAGE_COLOR_QUALITY_8 = 49;
  public static final int VT_GRAPHICS_LINK_IMAGE_ENCODING_FORMAT_GZD = 50;
  public static final int VT_GRAPHICS_LINK_IMAGE_SELECT_DEVICE_UNIFIED = 51;
  public static final int VT_GRAPHICS_LINK_IMAGE_CAPTURE_MODE_DEFAULT_SCALE = 52;
  public static final int VT_GRAPHICS_LINK_IMAGE_CAPTURE_MODE_INCREASE_SCALE = 53;
  public static final int VT_GRAPHICS_LINK_IMAGE_CAPTURE_MODE_DECREASE_SCALE = 54;
  public static final int VT_GRAPHICS_LINK_IMAGE_SELECT_DEVICE_PREVIOUS = 55;
  public static final int VT_GRAPHICS_LINK_IMAGE_DRAW_POINTER_INCREASE = 56;
  public static final int VT_GRAPHICS_LINK_IMAGE_DRAW_POINTER_DECREASE = 57;
  public static final int VT_GRAPHICS_LINK_IMAGE_DRAW_POINTER_NORMALIZE = 58;
  public static final int VT_GRAPHICS_LINK_IMAGE_COLOR_QUALITY_64 = 59;
  public static final int VT_GRAPHICS_LINK_IMAGE_COLOR_QUALITY_512 = 60;
  public static final int VT_GRAPHICS_LINK_IMAGE_COLOR_QUALITY_4096 = 61;
  public static final int VT_GRAPHICS_LINK_IMAGE_COLOR_QUALITY_125 = 62;
  public static final int VT_GRAPHICS_LINK_IMAGE_COLOR_QUALITY_27 = 63;
  public static final int VT_GRAPHICS_LINK_IMAGE_COLOR_QUALITY_262144 = 64;
  public static final int VT_GRAPHICS_LINK_IMAGE_COLOR_QUALITY_2097152 = 65;
  public static final int VT_GRAPHICS_LINK_IMAGE_COLOR_QUALITY_16 = 66;
  public static final int VT_GRAPHICS_LINK_IMAGE_COLOR_QUALITY_4 = 67;
  
  public static final String VT_CONNECTION_PROXY_NONE_STRING = "NONE";
  public static final String VT_CONNECTION_PROXY_SOCKS_STRING = "SOCKS";
  public static final String VT_CONNECTION_PROXY_HTTP_STRING = "HTTP";
  public static final String VT_CONNECTION_PROXY_PLUS_STRING = "PLUS";
  
  public static final String VT_CONNECTION_ENCRYPTION_NONE_STRING = "NONE";
  public static final String VT_CONNECTION_ENCRYPTION_SALSA_STRING = "SALSA";
  public static final String VT_CONNECTION_ENCRYPTION_GRAIN_STRING = "GRAIN";
  public static final String VT_CONNECTION_ENCRYPTION_RABBIT_STRING = "RABBIT";
  public static final String VT_CONNECTION_ENCRYPTION_ZUC_STRING = "ZUC";
  
  private static final DateFormat VT_ERA_DATEFORMAT;
  private static final Calendar VT_YEAR_CALENDAR;
  
  private static KeyPair VT_UNSAFE_TLS_KEYPAIR;
  private static SSLContext VT_UNSAFE_CLIENT_TLS_CONTEXT;
  private static SSLContext VT_UNSAFE_SERVER_MTLS_CONTEXT;
  private static SSLContext VT_UNSAFE_CLIENT_MTLS_CONTEXT;
  
  private static boolean initialized = false;
  
  static
  {
    if (!initialized)
    {
      initialize();
      //VTTLSUtilities.allowUnsafeTLSSettings();
    }
    
    VT_ERA_DATEFORMAT = new SimpleDateFormat("G", Locale.ENGLISH);
    VT_YEAR_CALENDAR = Calendar.getInstance();
  }
  
  public static final void initialize()
  {
    VTGraphicsSystem.initialize();
    VTHelpManager.initialize();
    
    initialized = true;
  }
  
  public static final KeyPair getUnsafeTLSKeyPair()
  {
    if (VT_UNSAFE_TLS_KEYPAIR == null)
    {
      VT_UNSAFE_TLS_KEYPAIR = VTTLSUtilities.createKeyPair("RSA", 2048, null);
    }
    return VT_UNSAFE_TLS_KEYPAIR;
  }
  
  public static final SSLContext getUnsafeTLSContext()
  {
    if (VT_UNSAFE_CLIENT_TLS_CONTEXT == null)
    {
      VT_UNSAFE_CLIENT_TLS_CONTEXT = createUnsafeTLSContext();
    }
    return VT_UNSAFE_CLIENT_TLS_CONTEXT;
  }
  
  public static final SSLContext getUnsafeMTLSContext(boolean client)
  {
    if (client)
    {
      if (VT_UNSAFE_CLIENT_MTLS_CONTEXT == null)
      {
        VT_UNSAFE_CLIENT_MTLS_CONTEXT = createUnsafeMTLSContext(client);
      }
      return VT_UNSAFE_CLIENT_MTLS_CONTEXT;
    }
    else
    {
      if (VT_UNSAFE_SERVER_MTLS_CONTEXT == null)
      {
        VT_UNSAFE_SERVER_MTLS_CONTEXT = createUnsafeMTLSContext(client);
      }
      return VT_UNSAFE_SERVER_MTLS_CONTEXT;
    }
  }
  
  public static final SSLContext createUnsafeTLSContext()
  {
    return VTTLSUtilities.createUnsafeTLSContext();
  }
  
  public static final SSLContext createUnsafeMTLSContext(boolean client)
  {
    return VTTLSUtilities.createUnsafeMTLSContext(getUnsafeTLSKeyPair(), VTTLSUtilities.createSelfSignedTLSCertificateEncodedData(getUnsafeTLSKeyPair(), client));
  }
  
  public static final int VT_ZIP_FILE_COMPRESS = 1;
  public static final int VT_ZIP_FILE_UNCOMPRESS = 2;
  public static final int VT_ZIP_FILE_DECOMPRESS = 3;
  
  public static final int VT_AUDIO_CODEC_SPEEX = 1;
  public static final int VT_AUDIO_CODEC_OPUS = 2;
  public static final int VT_AUDIO_CODEC_DEFAULT = VT_AUDIO_CODEC_OPUS;
  
  public static final int VT_AUDIO_CODEC_FRAME_MILLISECONDS = 20;
  public static final int VT_AUDIO_LINE_CAPTURE_BUFFER_MILLISECONDS = 160;
  public static final int VT_AUDIO_LINE_PLAYBACK_BUFFER_MILLISECONDS = 320;
  
  public static final String VT_VERSION = "v" + VTSystem.VT_MAJOR_VERSION + "." + VTSystem.VT_MINOR_VERSION + "." + VTSystem.VT_REVISION_VERSION;
  public static final String VT_YEAR = VT_ERA_DATEFORMAT.format(VT_YEAR_CALENDAR.getTime()) + " " + String.valueOf(VT_YEAR_CALENDAR.get(Calendar.YEAR));
  
  public static final CharsetEncoder getFlexibleCharsetEncoder(String charsetName)
  {
    CharsetEncoder encoder = null;
    
    if (charsetName != null)
    {
      try
      {
        encoder = Charset.forName(charsetName).newEncoder();
      }
      catch (Throwable t)
      {
        encoder = Charset.defaultCharset().newEncoder();
      }
    }
    else
    {
      encoder = Charset.defaultCharset().newEncoder();
    }
    
    encoder.replaceWith("_".getBytes());
    encoder.onMalformedInput(CodingErrorAction.REPLACE);
    encoder.onUnmappableCharacter(CodingErrorAction.REPLACE);
    
    return encoder;
  }
  
  public static final CharsetDecoder getFlexibleCharsetDecoder(String charsetName)
  {
    CharsetDecoder decoder = null;
    
    if (charsetName != null)
    {
      try
      {
        decoder = Charset.forName(charsetName).newDecoder();
      }
      catch (Throwable t)
      {
        decoder = Charset.defaultCharset().newDecoder();
      }
    }
    else
    {
      decoder = Charset.defaultCharset().newDecoder();
    }
    
    decoder.replaceWith("_");
    decoder.onMalformedInput(CodingErrorAction.REPLACE);
    decoder.onUnmappableCharacter(CodingErrorAction.REPLACE);
    
    return decoder;
  }
  
  public static final CharsetEncoder getStrictCharsetEncoder(String charsetName)
  {
    CharsetEncoder encoder = null;
    
    if (charsetName != null)
    {
      try
      {
        encoder = Charset.forName(charsetName).newEncoder();
      }
      catch (Throwable t)
      {
        encoder = Charset.defaultCharset().newEncoder();
      }
    }
    else
    {
      encoder = Charset.defaultCharset().newEncoder();
    }
    
    encoder.replaceWith("_".getBytes());
    encoder.onMalformedInput(CodingErrorAction.REPORT);
    encoder.onUnmappableCharacter(CodingErrorAction.REPORT);
    
    return encoder;
  }
  
  public static final CharsetDecoder getStrictCharsetDecoder(String charsetName)
  {
    CharsetDecoder decoder = null;
    
    if (charsetName != null)
    {
      try
      {
        decoder = Charset.forName(charsetName).newDecoder();
      }
      catch (Throwable t)
      {
        decoder = Charset.defaultCharset().newDecoder();
      }
    }
    else
    {
      decoder = Charset.defaultCharset().newDecoder();
    }
    
    decoder.replaceWith("_");
    decoder.onMalformedInput(CodingErrorAction.REPORT);
    decoder.onUnmappableCharacter(CodingErrorAction.REPORT);
    
    return decoder;
  }
}