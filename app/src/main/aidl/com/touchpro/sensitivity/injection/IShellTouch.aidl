package com.touchpro.sensitivity.injection;
interface IShellTouch {
  int uid();
  boolean gesture(int x, int y, int endX, int endY, int duration);
  void destroy() = 16777114;
}
