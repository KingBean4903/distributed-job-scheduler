package com.example.demo.exceptions;

public class WorkerCrashException extends RuntimeException {

	public WorkerCrashException(String message) {
		super(message);
	}
}
