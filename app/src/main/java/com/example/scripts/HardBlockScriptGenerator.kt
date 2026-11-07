package com.example.scripts

import com.example.data.CycleMode
import com.example.data.SystemConfigState
import java.util.Locale

object HardBlockScriptGenerator {

    fun generateRouterFirewallScript(config: SystemConfigState): String {
        val startH = config.studyStartHour
        val endH = config.studyEndHour
        val domains = config.blacklistedSitesCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val domainRules = domains.joinToString("\n") { domain ->
            """
            iptables -A CORAMIN_LOCK -m string --string "$domain" --algo bm -j REJECT --reject-with tcp-reset
            ip6tables -A CORAMIN_LOCK -m string --string "$domain" --algo bm -j REJECT
            """.trimIndent()
        }

        return """
#!/bin/sh
# ============================================================================
# CORAMIN HARDCORE OS // ROUTER FIREWALL 57/3 HARD-BLOCK ENGINE
# Target Gateway IP : ${config.homeRouterIp}
# Bound Wi-Fi SSID  : ${config.homeRouterSsid}
# Study Window      : ${String.format(Locale.US, "%02d:%02d", startH, config.studyStartMinute)} to ${String.format(Locale.US, "%02d:%02d", endH, config.studyEndMinute)}
# Cycle Mode        : ${config.cycleMode.label}
# ============================================================================

# 1. Create dedicated CORAMIN_LOCK chain in iptables / OpenWrt firewall.user
iptables -N CORAMIN_LOCK 2>/dev/null || iptables -F CORAMIN_LOCK
ip6tables -N CORAMIN_LOCK 2>/dev/null || ip6tables -F CORAMIN_LOCK

iptables -C FORWARD -j CORAMIN_LOCK 2>/dev/null || iptables -I FORWARD 1 -j CORAMIN_LOCK
ip6tables -C FORWARD -j CORAMIN_LOCK 2>/dev/null || ip6tables -I FORWARD 1 -j CORAMIN_LOCK

# 2. Populate Blacklisted Distraction Signatures (57-Minute Hard Lock)
$domainRules

# 3. Install Strict 57m LOCK / 3m FREE Cron Schedule (/etc/crontabs/root)
cat << 'EOF' > /etc/crontabs/coramin_57_3
# [00:00 -> 56:59] SLAM RED LOCKDOWN GATE AT MINUTE 00 OF EVERY STUDY HOUR
0 $startH-$endH * * * /usr/sbin/iptables -I FORWARD 1 -j CORAMIN_LOCK && logger -t CORAMIN "57M HARD LOCK ENGAGED"

# [57:00 -> 59:59] UNLOCK 3-MINUTE FREE WINDOW AT MINUTE 57 OF EVERY STUDY HOUR
57 $startH-$endH * * * /usr/sbin/iptables -D FORWARD -j CORAMIN_LOCK && logger -t CORAMIN "3M MICRO-BREAK UNLOCKED (180S)"
EOF

crontab /etc/crontabs/coramin_57_3
/etc/init.d/cron restart
echo "[CORAMIN OS] 57/3 Router Hard-Block Active on ${config.homeRouterIp} (${config.homeRouterSsid})"
        """.trimIndent()
    }

    fun generateMacroDroidBlueprint(config: SystemConfigState): String {
        val startStr = String.format(Locale.US, "%02d:%02d", config.studyStartHour, config.studyStartMinute)
        val endStr = String.format(Locale.US, "%02d:%02d", config.studyEndHour, config.studyEndMinute)
        val apps = config.blacklistedAppsCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val appsJsonArray = apps.joinToString(",\n      ") { "\"$it\"" }

        return """
{
  "macro_name": "CORAMIN_OS_57_3_HARD_LOCKDOWN",
  "category": "HARDCORE_ACCOUNTABILITY",
  "enabled": true,
  "variables": {
    "IS_57M_LOCK_ACTIVE": true,
    "HOME_ROUTER_SSID": "${config.homeRouterSsid}",
    "ROUTER_GATEWAY_IP": "${config.homeRouterIp}",
    "STUDY_WINDOW": "$startStr - $endStr"
  },
  "triggers": [
    {
      "type": "ApplicationLaunchedTrigger",
      "packages": [
      $appsJsonArray
      ]
    },
    {
      "type": "RegularIntervalTrigger",
      "interval_seconds": 60,
      "description": "Evaluate 57m Hard Lock (min 00-56) vs 3m Free Window (min 57-59)"
    }
  ],
  "constraints": [
    {
      "type": "TimeOfDayConstraint",
      "start_time": "$startStr",
      "end_time": "$endStr"
    },
    {
      "type": "WifiSsidConstraint",
      "ssid": "${config.homeRouterSsid}",
      "state": "CONNECTED"
    }
  ],
  "actions": [
    {
      "condition": "MINUTE_OF_HOUR < 57",
      "set_variable": { "IS_57M_LOCK_ACTIVE": true },
      "on_blacklisted_app_launch": [
        "KillBackgroundApp(foreground_package)",
        "PlaySirenWave(880Hz, 1320Hz, 1500ms)",
        "LaunchActivity('com.aistudio.coraminos.kxzpvr/.MainActivity')",
        "ShowToast('CORAMIN 57M HARD LOCK: DISTRACTION BLOCKED')"
      ]
    },
    {
      "condition": "MINUTE_OF_HOUR >= 57",
      "set_variable": { "IS_57M_LOCK_ACTIVE": false },
      "on_minute_57": [
        "PlayChime('3_MIN_FREE_WINDOW_UNLOCKED')",
        "StartCountdownOverlay(180)"
      ]
    },
    {
      "condition": "MINUTE_OF_HOUR == 0",
      "on_auto_relock": [
        "PlaySound('RED_LOCKDOWN_GATE_SLAM')",
        "LaunchActivity('com.aistudio.coraminos.kxzpvr/.MainActivity')"
      ]
    }
  ]
}
        """.trimIndent()
    }

    fun generateTaskerXmlProfile(config: SystemConfigState): String {
        val startStr = String.format(Locale.US, "%02d:%02d", config.studyStartHour, config.studyStartMinute)
        val endStr = String.format(Locale.US, "%02d:%02d", config.studyEndHour, config.studyEndMinute)
        val apps = config.blacklistedAppsCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("|")

        return """
<TaskerData sr="" dvi="1" tv="6.2.22">
  <!-- CORAMIN HARDCORE OS: 57M LOCK / 3M FREE TASKER ENFORCEMENT PROFILE -->
  <Profile sr="prof_coramin_57_3" ve="2">
    <cdate>1730880000000</cdate>
    <nme>Coramin 57/3 Hardcore Lockdown (${config.homeRouterSsid})</nme>
    <Time sr="con0">
      <fh>${config.studyStartHour}</fh>
      <fm>${config.studyStartMinute}</fm>
      <th>${config.studyEndHour}</th>
      <tm>${config.studyEndMinute}</tm>
    </Time>
    <State sr="con1" ve="2">
      <!-- Wifi Connected to Home Router -->
      <code>160</code>
      <Str sr="arg0" ve="3">${config.homeRouterSsid}</Str>
      <Str sr="arg1" ve="3">${config.homeRouterIp}</Str>
    </State>
    <App sr="con2" ve="2">
      <cls0>$apps</cls0>
    </App>
    <mid0>task_coramin_slam_gate</mid0>
  </Profile>

  <Task sr="task_coramin_slam_gate">
    <nme>Coramin_Enforce_57_3_Gate</nme>
    <!-- Action 1: Check if current minute is 00..56 (57m Hard Lock) -->
    <Action sr="act0" ve="7">
      <code>37</code> <!-- If %TIME_MINUTE < 57 -->
      <ConditionList sr="if">
        <Condition sr="c0" ve="3">
          <lhs>%TIME_MIN</lhs>
          <op>6</op> <!-- Less Than -->
          <rhs>57</rhs>
        </Condition>
      </ConditionList>
    </Action>
    <!-- Action 2: Immediately Force-Focus Coramin OS PDF Reader & Sound Alarm -->
    <Action sr="act1" ve="7">
      <code>20</code> <!-- Launch App: Coramin OS -->
      <App sr="arg0">
        <appPkg>com.aistudio.coraminos.kxzpvr</appPkg>
        <appClass>com.example.MainActivity</appClass>
      </App>
    </Action>
    <Action sr="act2" ve="7">
      <code>548</code> <!-- Flash Red Lockdown Alert -->
      <Str sr="arg0" ve="3">[CORAMIN 57M HARD LOCK] Active ($startStr-$endStr). Wait for XX:57 3m Free Window!</Str>
    </Action>
    <Action sr="act3" ve="7">
      <code>38</code> <!-- End If -->
    </Action>
  </Task>
</TaskerData>
        """.trimIndent()
    }
}
