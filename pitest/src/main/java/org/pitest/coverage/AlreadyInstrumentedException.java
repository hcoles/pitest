package org.pitest.coverage;

import java.io.Serial;

public class AlreadyInstrumentedException extends IllegalArgumentException {
  @Serial
  private static final long serialVersionUID = 1L;

  public AlreadyInstrumentedException(String msg) {
    super(msg);
  }
}
