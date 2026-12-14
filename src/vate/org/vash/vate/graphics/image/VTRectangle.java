package org.vash.vate.graphics.image;

public class VTRectangle
{
  public int x;
  public int y;
  public int width;
  public int height;
  
  public VTRectangle()
  {
    
  }
  
  public VTRectangle(int x, int y, int w, int h)
  {
    this.x = x;
    this.y = y;
    this.width = w;
    this.height = h;
  }
  
  public VTRectangle(VTRectangle r)
  {
    new VTRectangle(r.x, r.y, r.width, r.height);
  }
  
  public int right() { return x + width; }
  public int bottom() { return y + height; }
}