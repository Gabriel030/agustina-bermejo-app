package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;
import com.red_escuela.backend.shared.exception.ReportsErrorCode;

public class PasskeyNotAvailableException extends NotFoundException implements ReportsErrorCode {
}
