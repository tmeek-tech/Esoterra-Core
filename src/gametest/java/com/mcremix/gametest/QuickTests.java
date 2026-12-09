package com.mcremix.gametest;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

import org.objectweb.asm.Type;
import org.slf4j.Logger;

import com.mcremix.McRemix;
import com.mojang.logging.LogUtils;

import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestRegistry;
import net.minecraftforge.event.RegisterGameTestsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.gametest.GameTestHolder;

/**
 * Runs only some of the GameTests, for a change that does not need all of them: {@code ./gradlew runGameTestServer
 * -Pgametests=KilnTests,Flint*,OreTests.veins*} (tools/quicktest.py picks them from what changed). The build then sets
 * {@value #PROPERTY} to the patterns and enables a GameTest namespace no test has, so Forge's own scan of
 * {@code @GameTestHolder} classes registers none of this mod's tests, and this registers the ones that match instead:
 * whole classes by simple name, or {@code Class.method}, with {@code *} and {@code ?} as globs. A class's
 * {@code @BeforeBatch} and {@code @AfterBatch} methods come with any of its tests. With the property unset it does
 * nothing.
 * <p>
 * The tests that run stand on other spots of the test grid than in a whole run (spots are handed out in order), so a
 * test that depends on where it stands (RuinTests across chunk seams) can pass here and fail there or the other way.
 */
@Mod.EventBusSubscriber(modid = McRemix.ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class QuickTests {
	static final String PROPERTY = "esoterra_core.gametests";
	private static final Logger LOG = LogUtils.getLogger();

	private QuickTests() {}

	@SubscribeEvent
	public static void register(RegisterGameTestsEvent event) {
		String only = System.getProperty(PROPERTY, "").trim();
		if (only.isEmpty())
			return;
		List<Pattern[]> wanted = new ArrayList<>();
		for (String part : only.split("[,\\s]+")) {
			if (part.isEmpty())
				continue;
			int dot = part.lastIndexOf('.');
			String cls = dot < 0 ? part : part.substring(0, dot);
			String method = dot < 0 ? "*" : part.substring(dot + 1);
			wanted.add(new Pattern[] { glob(cls), glob(method) });
		}
		Type holder = Type.getType(GameTestHolder.class);
		Set<String> classes = new TreeSet<>();
		ModList.get().getAllScanData().forEach(data -> data.getAnnotations().stream()
				.filter(a -> holder.equals(a.annotationType()))
				.forEach(a -> classes.add(a.clazz().getClassName())));
		int tests = 0, matched = 0;
		for (String name : classes) {
			String simple = name.substring(name.lastIndexOf('.') + 1);
			List<Pattern> methods = new ArrayList<>();
			for (Pattern[] w : wanted)
				if (w[0].matcher(simple).matches())
					methods.add(w[1]);
			if (methods.isEmpty())
				continue;
			Class<?> type;
			try {
				type = Class.forName(name);
			} catch (ReflectiveOperationException | LinkageError e) {
				LOG.error("[quick tests] could not load {}: {}", name, e.toString());
				continue;
			}
			int before = tests;
			Method[] declared = type.getDeclaredMethods();
			Arrays.sort(declared, Comparator.comparing(Method::getName));
			for (Method m : declared) {
				boolean test = m.isAnnotationPresent(GameTest.class) || m.isAnnotationPresent(GameTestGenerator.class);
				boolean batch = m.isAnnotationPresent(BeforeBatch.class) || m.isAnnotationPresent(AfterBatch.class);
				if (!test && !batch)
					continue;
				if (test && methods.stream().noneMatch(p -> p.matcher(m.getName()).matches()))
					continue;
				GameTestRegistry.register(m, Set.of());
				if (test)
					tests++;
			}
			if (tests > before)
				matched++;
		}
		if (tests == 0)
			LOG.error("[quick tests] no GameTest matches '{}' (test classes are named by their simple names)", only);
		else
			LOG.info("[quick tests] {}: {} test{} from {} class{}", only, tests, tests == 1 ? "" : "s", matched,
				matched == 1 ? "" : "es");
	}

	private static Pattern glob(String glob) {
		StringBuilder re = new StringBuilder();
		for (char c : glob.toCharArray())
			re.append(c == '*' ? ".*" : c == '?' ? "." : Pattern.quote(String.valueOf(c)));
		return Pattern.compile(re.toString());
	}
}
