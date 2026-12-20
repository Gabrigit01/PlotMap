package com.plotmap.exception;

public class InvalidExcelException extends Exception {

    public InvalidExcelException(String message) {
        super(message);
    }

    public InvalidExcelException(String message, Throwable cause) {
        super(message, cause);
    }
}