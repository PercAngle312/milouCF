"""Reject non-game media before choosing a US revision or matching its art."""
import re

NON_GAME = re.compile(r"""(?ix)
\b(?:demos?|previews?|the\strial|possible\sproto|bonus\splaystation\sdisc|
bonus\sturbo\smode\sdisc|minolta|relay\s(?:version|station)|the\salbum|
personal\sorganizer|digital\scompanion|what\sis\sx'eye|king\sjames\sbible|
rev\sdisc\s*[2-9]|download-relay|nintendo\szone|the\smaking\sof|demonstration|sampler|kiosk|trailer|promo|prototype|beta|firmware|
jampack|gameshark|codebreaker|action\sreplay|xploder|game\sgenie|bios|
preview\s(?:disc|disk|cd)|service\sdisc|test\sdisc|boot\sdisc|bonus\sdisc|
start[-\s]?up\sdisc|soundtrack\sdisc|terminal\sdisc|utility\sdisc|
dvd\splayer|character\sunlock|distribution\s\d{4}|save\sdata|
(?:web|internet|nintendo\sds)\sbrowser|wi-fi\s(?:connection|kiosk)|
ds\s(?:broadcast|download\sstation)|movie\splayer|playstation\sunderground|
(?:dreamcast|playstation|xbox)\s(?:2\s)?magazine|nintendo\sds\sguide|
cheats?\s['’]?n\s+codes|sewing\smachine\soperation|infogenius|
pizza\shut\sdisc|asciiware\straining|seizou\skensa|flying\sbulbs|
namco\stransmission|playonline\sviewer|erase\sprogram|interactive\smulti-game
)\b|\((?:PAL|video|the\smaking\sof|sample|unl|pirate|aftermarket|hack|proto|debug|trade\sdemo)\b
""")

# Promo and utility discs whose names lack a demo tag. Keep IDs scoped to the system.
EXCLUDED_IDS = {
    'sony_playstation': {'SCUS-94960', 'SCUS-94799', 'SCUS-94472', 'SLUS-0XXXX',
                         'SCUS-94190', 'SCUS-94256'},
    'sony_playstation_2': {'SCUS-97153'},
    'nintendo_gamecube': {'GPXE01'},
}

def allowed(system, name, serial, publisher):
    if serial in EXCLUDED_IDS.get(system, ()):
        return False
    if re.search(r"\b(?:Promotional|Promotion|Atari Flashback|Arcade Legends Sega Mega Drive|Pokemon Box|PlayStation Picks|Blockbuster World Video Game Championship)\b",name,re.I):
        return False
    if NON_GAME.search(name):
        return False
    if system=='sony_playstation' and not serial.startswith(('SCUS-', 'SLUS-')):
        return False
    if system=='sony_playstation_2' and (not serial.startswith(('SCUS-', 'SLUS-')) or
            name.startswith(('989 Sports (USA)', 'Linux (for PlayStation', 'Welcome to the World of Online Gaming'))):
        return False
    if system=='sony_playstation_portable' and 'Bonus 3-Game DVD' in name:
        return False
    if system=='sega_genesis' and serial=='00000000-00' and '(World)' in name and not publisher:
        return False
    if system=='nintendo_gameboy_advance' and '(World)' in name and serial.endswith('J') and '(Ja)' in name:
        return False
    return True
