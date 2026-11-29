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
        20 to GreenGeo(front = LatLng(55.6233152, 13.0700567), center = LatLng(55.6233974, 13.0701409), back = LatLng(55.6234876, 13.0702332)),
        21 to GreenGeo(front = LatLng(55.6213754, 13.0731480), center = LatLng(55.6213447, 13.0732906), back = LatLng(55.6213055, 13.0734730)),
        22 to GreenGeo(front = LatLng(55.6240378, 13.0770548), center = LatLng(55.6241697, 13.0770727), back = LatLng(55.6242925, 13.0770893)),
        23 to GreenGeo(front = LatLng(55.6219684, 13.0771896), center = LatLng(55.6218564, 13.0770744), back = LatLng(55.6217494, 13.0769644)),
        24 to GreenGeo(front = LatLng(55.6167066, 13.0792658), center = LatLng(55.6165465, 13.0792918), back = LatLng(55.6163933, 13.0793168)),
        25 to GreenGeo(front = LatLng(55.6207850, 13.0783629), center = LatLng(55.6209202, 13.0784924), back = LatLng(55.6210421, 13.0786091)),
        26 to GreenGeo(front = LatLng(55.6201638, 13.0761448), center = LatLng(55.6200857, 13.0760004), back = LatLng(55.6200034, 13.0758483)),
        27 to GreenGeo(front = LatLng(55.6180326, 13.0710020), center = LatLng(55.6179411, 13.0708093), back = LatLng(55.6178585, 13.0706353))
    )

    /** Spellinje från bakre tee via eventuella brytpunkter till green. */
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
        20 to listOf(LatLng(55.6207473, 13.0694929), LatLng(55.6226071, 13.0693322), LatLng(55.6234075, 13.0701553)),
        21 to listOf(LatLng(55.6219472, 13.0704918), LatLng(55.6213390, 13.0733436)),
        22 to listOf(LatLng(55.6213609, 13.0751511), LatLng(55.6229655, 13.0769095), LatLng(55.6241897, 13.0770681)),
        23 to listOf(LatLng(55.6244676, 13.0781041), LatLng(55.6228341, 13.0780800), LatLng(55.6218599, 13.0770653)),
        24 to listOf(LatLng(55.6212976, 13.0791390), LatLng(55.6193295, 13.0787479), LatLng(55.6176583, 13.0791110), LatLng(55.6165308, 13.0793075)),
        25 to listOf(LatLng(55.6160588, 13.0785894), LatLng(55.6182435, 13.0773412), LatLng(55.6200234, 13.0776335), LatLng(55.6209377, 13.0785243)),
        26 to listOf(LatLng(55.6210744, 13.0778290), LatLng(55.6200863, 13.0759917)),
        27 to listOf(LatLng(55.6207269, 13.0741452), LatLng(55.6188041, 13.0726266), LatLng(55.6179389, 13.0708002))
    )

    /** Tee-position per hål och tee, placerad i OSM:s tee-rutor efter scorekortets längd. */
    val tees: Map<Int, Map<String, LatLng>> = mapOf(
        1 to mapOf("61" to LatLng(55.6168765, 13.0682793), "57" to LatLng(55.6170005, 13.0683105), "53" to LatLng(55.6171786, 13.0683554), "48" to LatLng(55.6173397, 13.0689100)),
        2 to mapOf("61" to LatLng(55.6225035, 13.0681777), "57" to LatLng(55.6224977, 13.0681337), "53" to LatLng(55.6224105, 13.0674337), "48" to LatLng(55.6224105, 13.0674337)),
        3 to mapOf("61" to LatLng(55.6206949, 13.0626571), "57" to LatLng(55.6208218, 13.0630787), "53" to LatLng(55.6208528, 13.0631806), "48" to LatLng(55.6210235, 13.0640104)),
        4 to mapOf("61" to LatLng(55.6216498, 13.0686941), "57" to LatLng(55.6214792, 13.0682257), "53" to LatLng(55.6214792, 13.0682257), "48" to LatLng(55.6213253, 13.0678329)),
        5 to mapOf("61" to LatLng(55.6205483, 13.0676746), "57" to LatLng(55.6205395, 13.0675417), "53" to LatLng(55.6205143, 13.0671581), "48" to LatLng(55.6202978, 13.0663653)),
        6 to mapOf("61" to LatLng(55.6203779, 13.0602842), "57" to LatLng(55.6202841, 13.0603996), "53" to LatLng(55.6202102, 13.0604904), "48" to LatLng(55.6200802, 13.0605791)),
        7 to mapOf("61" to LatLng(55.6193027, 13.0626556), "57" to LatLng(55.6193027, 13.0626556), "53" to LatLng(55.6193316, 13.0632704), "48" to LatLng(55.6193361, 13.0633699)),
        8 to mapOf("61" to LatLng(55.6164978, 13.0665720), "57" to LatLng(55.6163183, 13.0665510), "53" to LatLng(55.6162286, 13.0665404), "48" to LatLng(55.6160940, 13.0665246)),
        9 to mapOf("61" to LatLng(55.6135075, 13.0671894), "57" to LatLng(55.6135316, 13.0671918), "53" to LatLng(55.6136663, 13.0672054), "48" to LatLng(55.6139513, 13.0675498)),
        10 to mapOf("61" to LatLng(55.6165995, 13.0684435), "57" to LatLng(55.6162798, 13.0691925), "53" to LatLng(55.6162798, 13.0691925), "48" to LatLng(55.6161605, 13.0694384)),
        11 to mapOf("61" to LatLng(55.6147785, 13.0766767), "57" to LatLng(55.6147553, 13.0766085), "53" to LatLng(55.6147553, 13.0766085), "48" to LatLng(55.6147090, 13.0764719)),
        12 to mapOf("61" to LatLng(55.6131044, 13.0729519), "57" to LatLng(55.6130745, 13.0727190), "53" to LatLng(55.6130842, 13.0710526), "48" to LatLng(55.6130842, 13.0710526)),
        13 to mapOf("61" to LatLng(55.6118692, 13.0665418), "57" to LatLng(55.6118751, 13.0666428), "53" to LatLng(55.6118751, 13.0666428), "48" to LatLng(55.6118844, 13.0668012)),
        14 to mapOf("61" to LatLng(55.6122873, 13.0691207), "57" to LatLng(55.6123301, 13.0694419), "53" to LatLng(55.6124224, 13.0705486), "48" to LatLng(55.6124407, 13.0706941)),
        15 to mapOf("61" to LatLng(55.6150364, 13.0772104), "57" to LatLng(55.6148667, 13.0775818), "53" to LatLng(55.6148667, 13.0775818), "48" to LatLng(55.6147278, 13.0779996)),
        16 to mapOf("61" to LatLng(55.6122204, 13.0810702), "57" to LatLng(55.6122574, 13.0809251), "53" to LatLng(55.6122945, 13.0807800), "48" to LatLng(55.6126067, 13.0799366)),
        17 to mapOf("61" to LatLng(55.6127667, 13.0758084), "57" to LatLng(55.6127670, 13.0758089), "53" to LatLng(55.6128690, 13.0759651), "48" to LatLng(55.6130078, 13.0762138)),
        18 to mapOf("61" to LatLng(55.6150211, 13.0761865), "57" to LatLng(55.6150451, 13.0761190), "53" to LatLng(55.6154068, 13.0750674), "48" to LatLng(55.6154196, 13.0750311)),
        19 to mapOf("61" to LatLng(55.6172321, 13.0688107), "57" to LatLng(55.6173376, 13.0689100), "53" to LatLng(55.6174170, 13.0689848), "48" to LatLng(55.6179258, 13.0693348)),
        20 to mapOf("61" to LatLng(55.6207341, 13.0694930), "57" to LatLng(55.6209146, 13.0695045), "53" to LatLng(55.6210044, 13.0694967), "48" to LatLng(55.6212748, 13.0694976)),
        21 to mapOf("61" to LatLng(55.6219531, 13.0704628), "57" to LatLng(55.6217792, 13.0709449), "53" to LatLng(55.6217632, 13.0710194), "48" to LatLng(55.6213724, 13.0713800)),
        22 to mapOf("61" to LatLng(55.6213850, 13.0751878), "57" to LatLng(55.6214728, 13.0755826), "53" to LatLng(55.6215496, 13.0756668), "48" to LatLng(55.6218941, 13.0762701)),
        23 to mapOf("61" to LatLng(55.6244871, 13.0781000), "57" to LatLng(55.6242730, 13.0780917), "53" to LatLng(55.6242666, 13.0780916), "48" to LatLng(55.6237131, 13.0782395)),
        24 to mapOf("61" to LatLng(55.6212831, 13.0791415), "57" to LatLng(55.6209653, 13.0791489), "53" to LatLng(55.6208759, 13.0791311), "48" to LatLng(55.6201797, 13.0791957)),
        25 to mapOf("61" to LatLng(55.6160363, 13.0786013), "57" to LatLng(55.6167002, 13.0780862), "53" to LatLng(55.6167002, 13.0780862), "48" to LatLng(55.6171138, 13.0777216)),
        26 to mapOf("61" to LatLng(55.6210810, 13.0778405), "57" to LatLng(55.6208679, 13.0775391), "53" to LatLng(55.6208057, 13.0774240), "48" to LatLng(55.6206186, 13.0772832)),
        27 to mapOf("61" to LatLng(55.6207000, 13.0741268), "57" to LatLng(55.6201546, 13.0739260), "53" to LatLng(55.6200722, 13.0738609), "48" to LatLng(55.6197040, 13.0737071))
    )

    /** Hållängd i meter per hål och tee enligt scorekortet (tools/hole_lengths.csv). */
    val teeLengths: Map<Int, Map<String, Int>> = mapOf(
        1 to mapOf("61" to 355, "57" to 340, "53" to 320, "48" to 300),
        2 to mapOf("61" to 445, "57" to 440, "53" to 395, "48" to 395),
        3 to mapOf("61" to 380, "57" to 350, "53" to 340, "48" to 290),
        4 to mapOf("61" to 180, "57" to 145, "53" to 145, "48" to 115),
        5 to mapOf("61" to 325, "57" to 315, "53" to 290, "48" to 245),
        6 to mapOf("61" to 165, "57" to 145, "53" to 135, "48" to 120),
        7 to mapOf("61" to 340, "57" to 340, "53" to 305, "48" to 295),
        8 to mapOf("61" to 340, "57" to 320, "53" to 310, "48" to 295),
        9 to mapOf("61" to 355, "57" to 345, "53" to 330, "48" to 295),
        10 to mapOf("61" to 410, "57" to 345, "53" to 345, "48" to 325),
        11 to mapOf("61" to 285, "57" to 280, "53" to 280, "48" to 270),
        12 to mapOf("61" to 395, "57" to 380, "53" to 280, "48" to 280),
        13 to mapOf("61" to 135, "57" to 125, "53" to 125, "48" to 115),
        14 to mapOf("61" to 520, "57" to 500, "53" to 430, "48" to 420),
        15 to mapOf("61" to 375, "57" to 345, "53" to 345, "48" to 315),
        16 to mapOf("61" to 310, "57" to 300, "53" to 290, "48" to 230),
        17 to mapOf("61" to 180, "57" to 165, "53" to 150, "48" to 130),
        18 to mapOf("61" to 465, "57" to 460, "53" to 390, "48" to 380),
        19 to mapOf("61" to 380, "57" to 360, "53" to 350, "48" to 290),
        20 to mapOf("61" to 310, "57" to 290, "53" to 280, "48" to 250),
        21 to mapOf("61" to 190, "57" to 155, "53" to 150, "48" to 120),
        22 to mapOf("61" to 340, "57" to 320, "53" to 310, "48" to 260),
        23 to mapOf("61" to 320, "57" to 295, "53" to 285, "48" to 235),
        24 to mapOf("61" to 530, "57" to 495, "53" to 485, "48" to 410),
        25 to mapOf("61" to 570, "57" to 490, "53" to 490, "48" to 440),
        26 to mapOf("61" to 160, "57" to 130, "53" to 120, "48" to 100),
        27 to mapOf("61" to 380, "57" to 320, "53" to 310, "48" to 270)
    )
}
