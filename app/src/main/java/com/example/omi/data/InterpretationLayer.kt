package com.example.omi.data

import com.example.omi.domain.AudioClassificationResult
import com.example.omi.domain.CategoryScore

//the only function you use from this class is the getOutputLabels() function, dont worry about the other stuff, its miscellaneous.
/*To call this function:
val interpreter = InterpretationLayer()
val naturalLanguagePrompts = interpreter.getOutputLabels(audioclassificationResult) */

//this class takes AudioClassificationResult from classify() function and prunes the labels with a low score.
// It also outputs distinct labels to prevent overlap.
//call getOutputLabels(labels1: AudioClassificationResult) method to get labels which are in natural language

public class InterpretationLayer {
    private val outputLabels: MutableList<CategoryScore> = mutableListOf()
    private val naturalLanguageLabels: MutableList<String> = mutableListOf()


    fun getNaturalLabel(): MutableList<String> {
        return naturalLanguageLabels
    }

    fun getLabel(): List<CategoryScore>{
        return outputLabels
    }



    fun processLabels(labels1: AudioClassificationResult){
        outputLabels.clear()
        naturalLanguageLabels.clear()
        for (category: CategoryScore in labels1.categories) {
            val consolidateCategory = labelToCategoryMap[category.label.lowercase()]
            if (consolidateCategory != null) {
                // Check if we already added a CategoryScore with this consolidated label
                val exists = outputLabels.any { it.label == consolidateCategory }
                if (!exists) {
                    // Option A: If CategoryScore is a data class, create/copy with the new label
                    val updatedCategory = category.copy(label = consolidateCategory)
                    outputLabels.add(updatedCategory)
                }
            }
        }
        for (label in outputLabels) {
            val prompt = labelToNaturalLanguageMap[label.label] ?: "sound of $label"
            if (prompt !in naturalLanguageLabels) {
                naturalLanguageLabels.add(prompt)
            }
        }
    }
    //////////////////////////////////natural language processing///////////////////////////////////////////////////////////////////////////////
    private val labelToNaturalLanguageMap: Map<String, String> = mapOf(
        // Vocal Noises
        "speech" to "sound of human speech",
        "laughter" to "sound of human laughter",
        "cheering" to "sound of cheering and applause",
        "crying" to "sound of a person crying",
        "coughing" to "sound of a person coughing",
        "sneeze" to "sound of a person sneezing",
        "yawn" to "sound of a person yawning",
        "vocal_sounds" to "human vocal sound",

        // Animals + Nature
        "dogSounds" to "sound of a dog barking",
        "catSounds" to "sound of a cat meowing",
        "livestockAndFarm" to "sound of farm animals",
        "birds" to "sound of birds singing",
        "insectsAndAmphibians" to "sound of insects buzzing",
        "wildAnimals" to "sound of wild animal roaring",
        "weather" to "sound of rain and thunder",
        "waterSounds" to "sound of flowing water",

        // Music & Instruments
        "guitarsAndStrings" to "sound of a guitar playing",
        "bowedStrings" to "sound of a violin playing",
        "pianosAndKeyboards" to "sound of a piano playing",
        "drumsAndPercussion" to "sound of drums playing",
        "brassAndWoodwinds" to "sound of a saxophone playing",
        "singingAndChoir" to "sound of singing voices",

        // Domestic & Environment
        "kitchenAndCooking" to "sound of kitchen cooking",
        "cleaningAndAppliances" to "sound of a vacuum cleaner",
        "clocksAndTimers" to "sound of a clock ticking",
        "doorsAndFurniture" to "sound of a door knocking",
        "glassAndImpact" to "sound of glass breaking",

        // Transport & Vehicles
        "engineAndCars" to "sound of a car engine",
        "largeRoadTransport" to "sound of a truck engine",
        "railTransport" to "sound of a train passing",
        "aircraft" to "sound of an airplane flying",
        "watercraft" to "sound of a boat engine",
        "sirens" to "sound of an emergency siren",

        // Industry & Tools
        "powerTools" to "sound of a power tool drilling",
        "manualTools" to "sound of a hammer hitting",
        "heavyIndustry" to "sound of industrial machinery",

        // Signals & Explosions
        "alarmsAndBeeps" to "sound of an alarm ringing",
        "phonesAndTelecom" to "sound of a telephone ringing",
        "explosionsAndWeapons" to "sound of an explosion"
    )

    ///////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
    private val labelToCategoryMap: Map<String, String> by lazy {
        buildMap {
            fun register(categoryName: String, sounds: List<String>) {
                sounds.forEach { sound -> put(sound.lowercase(), categoryName) }
            }
            // 1. Vocal Noises (8)
            register("speech", speech)
            register("laughter", laughter)
            register("cheering", cheering)
            register("crying", crying)
            register("coughing", coughing)
            register("sneeze", sneeze)
            register("yawn", yawn)
            register("vocal_sounds", vocal_sounds)

            // 2. Animals + Nature (8)
            register("dogSounds", dogSounds)
            register("catSounds", catSounds)
            register("livestockAndFarm", livestockAndFarm)
            register("birds", birds)
            register("insectsAndAmphibians", insectsAndAmphibians)
            register("wildAnimals", wildAnimals)
            register("weather", weather)
            register("waterSounds", waterSounds)

            // 3. Music & Instruments (6)
            register("guitarsAndStrings", guitarsAndStrings)
            register("bowedStrings", bowedStrings)
            register("pianosAndKeyboards", pianosAndKeyboards)
            register("drumsAndPercussion", drumsAndPercussion)
            register("brassAndWoodwinds", brassAndWoodwinds)
            register("singingAndChoir", singingAndChoir)

            // 4. Domestic & Everyday Environment (5)
            register("kitchenAndCooking", kitchenAndCooking)
            register("cleaningAndAppliances", cleaningAndAppliances)
            register("clocksAndTimers", clocksAndTimers)
            register("doorsAndFurniture", doorsAndFurniture)
            register("glassAndImpact", glassAndImpact)

            // 5. Transport & Vehicles (6)
            register("engineAndCars", engineAndCars)
            register("largeRoadTransport", largeRoadTransport)
            register("railTransport", railTransport)
            register("aircraft", aircraft)
            register("watercraft", watercraft)
            register("sirens", sirens)

            // 6. Industry & Tools (3)
            register("powerTools", powerTools)
            register("manualTools", manualTools)
            register("heavyIndustry", heavyIndustry)

            // 7. Signals & Explosions (3)
            register("alarmsAndBeeps", alarmsAndBeeps)
            register("phonesAndTelecom", phonesAndTelecom)
            register("explosionsAndWeapons", explosionsAndWeapons)
        }
    }





    ///////////////////////menu of sounds: Total 39 distinct labels////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
    //vocal noises
    private val speech: List<String> = listOf("Speech", "Child speech", "Conversation", "Narrative", "Whispering", "Shout", "Yell", "Chatter", "Hubbub", "Babbling")
    private val laughter: List<String> = listOf("Laughter", "Giggle", "Snicker", "Chuckle", "Chortle", "Cackle")
    private val cheering: List<String> = listOf("Cheering", "Applause", "Clapping", "Crowd", "Audience")
    private val crying: List<String> = listOf("Crying", "Sobbing", "Baby cry", "Whimper", "Screaming", "Groan", "Grunt", "Whine")
    private val coughing: List<String> = listOf("Cough", "Throat Clearing", "Gasp", "Snort", "Panting", "Gasp")
    private val sneeze: List<String> = listOf("Sneeze", "Snort")
    private val yawn: List<String> = listOf("Yawn", "Sigh")
    private val vocal_sounds: List<String> = listOf("Burp", "Hiccup", "Whistling", "Eructation")

    //Animals + nature
    private val dogSounds: List<String> = listOf("Dog", "Bark", "Growl", "Howl", "Whimper (dog)", "Yip")
    private val catSounds: List<String> = listOf("Cat", "Meow", "Purr", "Hiss (cat)")
    private val livestockAndFarm: List<String> = listOf("Cattle", "Moo", "Pig", "Oink", "Sheep", "Bleat", "Goat", "Fowl", "Chicken", "Roost", "Cluck", "Gobble", "Horse", "Neigh", "Clip-clop")
    private val birds: List<String> = listOf("Bird", "Bird vocalization", "Chirp", "Squawk", "Crow", "Hoot", "Owl", "Pigeon", "Coo")
    private val insectsAndAmphibians: List<String> = listOf("Frog", "Croak", "Insect", "Fly", "Bee", "Buzz", "Mosquito", "Cricket")
    private val wildAnimals: List<String> = listOf("Wild animals", "Roar", "Lion", "Tiger", "Elephant", "Monkey")
    private val weather: List<String> = listOf("Wind", "Thunder", "Rain")
    private val waterSounds: List<String> = listOf("Raindrop", "Water", "Stream", "Waterfall", "Waves", "Ocean", "Bubbles")

    // 3. Music & Instruments
    private val guitarsAndStrings: List<String> = listOf(
        "Plucked string instrument", "Strum", "Acoustic guitar", "Electric guitar",
        "Bass guitar", "Banjo", "Ukulele", "Harp", "Mandolin")
    private  val bowedStrings: List<String> = listOf(
        "Violin", "Fiddle", "Cello", "Double bass")
    private val pianosAndKeyboards: List<String> = listOf(
        "Piano", "Organ", "Keyboard (musical)", "Electric piano", "Synthesizer")
    private val drumsAndPercussion: List<String> = listOf(
        "Drums", "Drum kit", "Snare drum", "Bass drum", "Timpani",
        "Cymbal", "Tambourine", "Maraca", "Gong", "Cowbell", "Hi-hat")
    private val brassAndWoodwinds: List<String> = listOf(
        "Flute", "Clarinet", "Saxophone", "Trumpet", "Trombone",
        "Brass instrument", "Harmonica", "Bagpipes", "Accordion")
    private val singingAndChoir: List<String> = listOf(
        "Singing", "Choir", "Yodeling", "Beatboxing", "Vocal music")

    // 4. Domestic & Everyday Environment
    private val kitchenAndCooking: List<String> = listOf(
        "Cooking", "Frying", "Sizzle", "Microwave oven", "Blender",
        "Kettle", "Dishwasher", "Cutlery", "Silverware")
    private val cleaningAndAppliances: List<String> = listOf(
        "Vacuum cleaner", "Washing machine", "Hair dryer")
    private val clocksAndTimers: List<String> = listOf(
        "Clock", "Alarm clock", "Ticking", "Tick-tock")
    private val doorsAndFurniture: List<String> = listOf(
        "Door", "Knock", "Doorbell", "Sliding door", "Cabinet",
        "Drawer", "Key", "Lock", "Creak", "Squeak")
    private val glassAndImpact: List<String> = listOf(
        "Glass", "Shatter", "Crash", "Break", "Splinter", "Smash")


    // 5. Transport & Vehicles
    private val engineAndCars: List<String> = listOf(
        "Motor vehicle", "Engine", "Car", "Car passing", "Engine starting",
        "Horn", "Tire squeal", "Idling", "Acceleration")
    private val largeRoadTransport: List<String> = listOf(
        "Truck", "Bus", "Motorcycle", "Engine revving")
    private val railTransport: List<String> = listOf(
        "Train", "Train horn", "Rail transport", "Subway", "Locomotive")
    private val aircraft: List<String> = listOf(
        "Aircraft", "Airplane", "Helicopter", "Jet engine", "Propeller")
    private val watercraft: List<String> = listOf(
        "Boat", "Watercraft", "Ship", "Outboard motor")
    private val sirens: List<String> = listOf(
        "Siren", "Police car", "Ambulance", "Fire engine", "Emergency vehicle")


    // 6. Industry & Tools
    private val powerTools: List<String> = listOf(
        "Power tool", "Drill", "Saw", "Chainsaw", "Screwdriver", "Lawnmower", "Grinding")
    private val manualTools: List<String> = listOf(
        "Hammer", "Nail", "Anvil", "Shovel")
    private val heavyIndustry: List<String> = listOf(
        "Machinery", "Factory", "Construction", "Excavator", "Conveyor belt")


    // 7. Signals & Explosions
    private val alarmsAndBeeps: List<String> = listOf(
        "Alarm", "Smoke detector", "Fire alarm", "Buzzer", "Bleep", "Beep", "Pager")
    private val phonesAndTelecom: List<String> = listOf(
        "Telephone", "Ringtone", "Cell phone", "Dial tone")
    private val explosionsAndWeapons: List<String> = listOf(
        "Explosion", "Gunshot", "Artillery", "Fireworks", "Boom", "Crackle", "Detonation")

}