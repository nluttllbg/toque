package com.touchpro.sensitivity.injection;
interface IShellTouch {
  int uid() = 0;
  boolean gesture(int x, int y, int endX, int endY, int duration) = 1;
  void destroy() = 16777114;
}
