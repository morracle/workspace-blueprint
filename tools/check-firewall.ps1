$node = (Get-Command node).Source
$filters = Get-NetFirewallApplicationFilter -Program $node -ErrorAction SilentlyContinue
foreach ($f in $filters) {
    $r = Get-NetFirewallRule -AssociatedNetFirewallApplicationFilter $f -ErrorAction SilentlyContinue
    if ($r) {
        Write-Host ("{0,-45} dir={1,-7} action={2,-5} profile={3,-8} enabled={4}" -f $r.DisplayName, $r.Direction, $r.Action, $r.Profile, $r.Enabled)
    }
}
Write-Host "--- port 8790 rules ---"
Get-NetFirewallPortFilter -Protocol TCP -ErrorAction SilentlyContinue |
    Where-Object { $_.LocalPort -eq 8790 } |
    ForEach-Object {
        $r = $_ | Get-NetFirewallRule -ErrorAction SilentlyContinue
        if ($r) { Write-Host ("{0} action={1} profile={2} enabled={3}" -f $r.DisplayName, $r.Action, $r.Profile, $r.Enabled) }
    }
