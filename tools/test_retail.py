import unittest
from retail import allowed

class RetailTest(unittest.TestCase):
    def test_excluded(self):
        for name in ['PlayStation Underground', 'Game Boy Player Start-Up Disc', 'Jampack',
                     'Ace (Trade Demo)', 'DS Download Station', 'Web Browser 2.0', 'Test Disc',
                     'Ace (Save Data)', 'Ace (Video)', 'GameShark', 'Trailer', 'Ace (Wi-Fi Kiosk)',
                     'Rayman (Playable Game Preview)', 'Minolta 2420 Adj. Program', 'Sonic Adventure 2 - The Trial',
                     'Game (Rev disc 2)', 'Transformers Demo Card', 'Squaresoft Mode 7 Demo', 'Secret Egg Distribution 2011']:
            self.assertFalse(allowed('system',name+' (USA)','',''),name)

    def test_actual_games(self):
        for name in ['Test Drive 6','Johnny Test','LEGO Star Wars - The Video Game',
                     'DemoN Front', 'Demon Attack', 'Demolition Man', 'Game & Watch Gallery',
                     'Discworld','Sonic Adventure 2 Battle','Dot Hack G.U. Vol. 1 - Rebirth']:
            self.assertTrue(allowed('system',name+' (USA)','',''),name)

    def test_untagged_media(self):
        self.assertFalse(allowed('sony_playstation','Slim Jim (USA)','SCUS-94472',''))
        self.assertFalse(allowed('sony_playstation_2',"Vans Warped Tour '01 (USA)",'SCUS-97153',''))
        self.assertTrue(allowed('sony_playstation','Test Drive 6 (USA)','SLUS-00839',''))

    def test_school_edition(self):
        self.assertFalse(allowed('sony_playstation','Classroom (USA)','LSP-123',''))
        self.assertTrue(allowed('sony_playstation','Game (USA)','SCUS-12345',''))
