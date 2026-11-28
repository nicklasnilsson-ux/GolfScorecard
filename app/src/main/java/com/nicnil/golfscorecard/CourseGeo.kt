package com.nicnil.golfscorecard

/**
 * Spellinjer och greenpositioner för Malmö Burlöv GK:s 27 hål (fysiska hålnummer 1–27).
 * Genererad av tools/generate_course_geo.py — ändra inte för hand.
 *
 * Data © OpenStreetMap contributors, ODbL (https://www.openstreetmap.org/copyright).
 */
object CourseGeo {
    /** Greenens fram-, mitt- och bakkant längs spelriktningen. */
    val greens: Map<Int, GreenGeo> = mapOf(
        1 to GreenGeo(front = LatLng(55.6198845, 13.0693287), center = LatLng(55.6199835, 13.0693909), back = LatLng(55.6200936, 13.0694601)),
        2 to GreenGeo(front = LatLng(55.6208354, 13.0621763), center = LatLng(55.6207690, 13.0620817), back = LatLng(55.6207018, 13.0619861)),
        3 to GreenGeo(front = LatLng(55.6218437, 13.0680031), center = LatLng(55.6218687, 13.0682585), back = LatLng(55.6218887, 13.0684637)),
        4 to GreenGeo(front = LatLng(55.6208349, 13.0664606), center = LatLng(55.6207713, 13.0662863), back = LatLng(55.6207351, 13.0661872)),
        5 to GreenGeo(front = LatLng(55.6201726, 13.0626748), center = LatLng(55.6201625, 13.0625714), back = LatLng(55.6201462, 13.0624036)),
        6 to GreenGeo(front = LatLng(55.6192629, 13.0616479), center = LatLng(55.6192110, 13.0617117), back = LatLng(55.6191497, 13.0617870)),
        7 to GreenGeo(front = LatLng(55.6188089, 13.0673805), center = LatLng(55.6187280, 13.0675265), back = LatLng(55.6186485, 13.0676701)),
        8 to GreenGeo(front = LatLng(55.6135856, 13.0658697), center = LatLng(55.6134890, 13.0658146), back = LatLng(55.6134062, 13.0657675)),
        9 to GreenGeo(front = LatLng(55.6164905, 13.0671623), center = LatLng(55.6166214, 13.0671307), back = LatLng(55.6167226, 13.0671062)),
        10 to GreenGeo(front = LatLng(55.6149026, 13.0738889), center = LatLng(55.6148623, 13.0740644), back = LatLng(55.6148245, 13.0742287)),
        11 to GreenGeo(front = LatLng(55.6136265, 13.0728031), center = LatLng(55.6136017, 13.0726713), back = LatLng(55.6135801, 13.0725572)),
        12 to GreenGeo(front = LatLng(55.6122468, 13.0670884), center = LatLng(55.6122050, 13.0668755), back = LatLng(55.6121685, 13.0666902)),
        13 to GreenGeo(front = LatLng(55.6119831, 13.0684351), center = LatLng(55.6119941, 13.0686220), back = LatLng(55.6120086, 13.0688708)),
        14 to GreenGeo(front = LatLng(55.6141348, 13.0761466), center = LatLng(55.6142630, 13.0763519), back = LatLng(55.6143601, 13.0765074)),
        15 to GreenGeo(front = LatLng(55.6127377, 13.0810763), center = LatLng(55.6126042, 13.0812073), back = LatLng(55.6124888, 13.0813206)),
        16 to GreenGeo(front = LatLng(55.6127339, 13.0767009), center = LatLng(55.6127008, 13.0764616), back = LatLng(55.6126710, 13.0762457)),
        17 to GreenGeo(front = LatLng(55.6138047, 13.0773995), center = LatLng(55.6138889, 13.0775284), back = LatLng(55.6139805, 13.0776688)),
        18 to GreenGeo(front = LatLng(55.6170332, 13.0698897), center = LatLng(55.6170723, 13.0697432), back = LatLng(55.6171240, 13.0695491)),
        19 to GreenGeo(front = LatLng(55.6200725, 13.0715215), center = LatLng(55.6201880, 13.0716283), back = LatLng(55.6203040, 13.0717356)),
        20 to GreenGeo(front = LatLng(55.6233347, 13.0700504), center = LatLng(55.6233974, 13.0701409), back = LatLng(55.6234756, 13.0702536)),
        21 to GreenGeo(front = LatLng(55.6213754, 13.0731480), center = LatLng(55.6213447, 13.0732906), back = LatLng(55.6213055, 13.0734730)),
        22 to GreenGeo(front = LatLng(55.6240378, 13.0770548), center = LatLng(55.6241697, 13.0770727), back = LatLng(55.6242925, 13.0770893)),
        23 to GreenGeo(front = LatLng(55.6219684, 13.0771896), center = LatLng(55.6218564, 13.0770744), back = LatLng(55.6217494, 13.0769644)),
        24 to GreenGeo(front = LatLng(55.6167062, 13.0792643), center = LatLng(55.6165465, 13.0792918), back = LatLng(55.6163934, 13.0793183)),
        25 to GreenGeo(front = LatLng(55.6207850, 13.0783629), center = LatLng(55.6209202, 13.0784924), back = LatLng(55.6210421, 13.0786091)),
        26 to GreenGeo(front = LatLng(55.6201638, 13.0761448), center = LatLng(55.6200857, 13.0760004), back = LatLng(55.6200034, 13.0758483)),
        27 to GreenGeo(front = LatLng(55.6180326, 13.0710020), center = LatLng(55.6179411, 13.0708093), back = LatLng(55.6178585, 13.0706353))
    )

    /** Spellinje från tee via eventuella brytpunkter till green. */
    val holeLines: Map<Int, List<LatLng>> = mapOf(
        1 to listOf(LatLng(55.6170853, 13.0683296), LatLng(55.6191049, 13.0688389), LatLng(55.6200062, 13.0694050)),
        2 to listOf(LatLng(55.6224781, 13.0680106), LatLng(55.6220640, 13.0648829), LatLng(55.6213728, 13.0629408), LatLng(55.6207621, 13.0620671)),
        3 to listOf(LatLng(55.6206847, 13.0626219), LatLng(55.6216166, 13.0656810), LatLng(55.6218639, 13.0682957)),
        4 to listOf(LatLng(55.6214858, 13.0682446), LatLng(55.6207833, 13.0662911)),
        5 to listOf(LatLng(55.6205357, 13.0674239), LatLng(55.6203285, 13.0642769), LatLng(55.6201641, 13.0625540)),
        6 to listOf(LatLng(55.6203166, 13.0603530), LatLng(55.6192020, 13.0617277)),
        7 to listOf(LatLng(55.6193366, 13.0634009), LatLng(55.6194637, 13.0661989), LatLng(55.6187316, 13.0675136)),
        8 to listOf(LatLng(55.6163248, 13.0665390), LatLng(55.6143542, 13.0663076), LatLng(55.6134802, 13.0658083)),
        9 to listOf(LatLng(55.6136072, 13.0671920), LatLng(55.6155569, 13.0673881), LatLng(55.6166154, 13.0671334)),
        10 to listOf(LatLng(55.6165772, 13.0685083), LatLng(55.6153060, 13.0721345), LatLng(55.6148606, 13.0741029)),
        11 to listOf(LatLng(55.6147433, 13.0766002), LatLng(55.6138405, 13.0739369), LatLng(55.6135996, 13.0726704)),
        12 to listOf(LatLng(55.6130848, 13.0728111), LatLng(55.6125442, 13.0686000), LatLng(55.6122030, 13.0668625)),
        13 to listOf(LatLng(55.6118806, 13.0666855), LatLng(55.6119900, 13.0686178)),
        14 to listOf(LatLng(55.6122794, 13.0690587), LatLng(55.6128112, 13.0732820), LatLng(55.6136056, 13.0752989), LatLng(55.6142895, 13.0763672)),
        15 to listOf(LatLng(55.6150250, 13.0772362), LatLng(55.6136542, 13.0801767), LatLng(55.6125859, 13.0812538)),
        16 to listOf(LatLng(55.6122645, 13.0808926), LatLng(55.6129445, 13.0782256), LatLng(55.6127102, 13.0764536)),
        17 to listOf(LatLng(55.6128286, 13.0759039), LatLng(55.6138916, 13.0775461)),
        18 to listOf(LatLng(55.6150682, 13.0760637), LatLng(55.6160777, 13.0732161), LatLng(55.6167767, 13.0708515), LatLng(55.6170597, 13.0697167)),
        19 to listOf(LatLng(55.6170512, 13.0686918), LatLng(55.6192400, 13.0707516), LatLng(55.6201826, 13.0716299)),
        20 to listOf(LatLng(55.6207473, 13.0694929), LatLng(55.6220607, 13.0693602), LatLng(55.6230490, 13.0696385), LatLng(55.6234075, 13.0701553)),
        21 to listOf(LatLng(55.6219472, 13.0704918), LatLng(55.6213390, 13.0733436)),
        22 to listOf(LatLng(55.6213609, 13.0751511), LatLng(55.6229655, 13.0769095), LatLng(55.6241897, 13.0770681)),
        23 to listOf(LatLng(55.6244676, 13.0781041), LatLng(55.6228341, 13.0780800), LatLng(55.6218599, 13.0770653)),
        24 to listOf(LatLng(55.6212976, 13.0791390), LatLng(55.6184390, 13.0789650), LatLng(55.6165308, 13.0793075)),
        25 to listOf(LatLng(55.6160588, 13.0785894), LatLng(55.6182435, 13.0773412), LatLng(55.6200234, 13.0776335), LatLng(55.6209377, 13.0785243)),
        26 to listOf(LatLng(55.6210744, 13.0778290), LatLng(55.6200863, 13.0759917)),
        27 to listOf(LatLng(55.6207269, 13.0741452), LatLng(55.6188041, 13.0726266), LatLng(55.6179389, 13.0708002))
    )
}
