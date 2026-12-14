package com.tgwgroup.MiRearScreenSwitcher;

/** Minimal AIDL surface needed to exercise RearDisplayHelper in JVM tests. */
public interface ITaskService {
    String executeShellCommandWithResult(String cmd);
}
