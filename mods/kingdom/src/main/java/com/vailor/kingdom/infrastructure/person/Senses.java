package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.Post;
import com.vailor.kingdom.domain.mind.Activity;
import com.vailor.kingdom.domain.mind.Hours;
import com.vailor.kingdom.domain.mind.Situation;
import com.vailor.kingdom.domain.mind.Threat;
import com.vailor.kingdom.domain.person.Bond;
import com.vailor.kingdom.domain.person.Orders;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.person.Temper;
import com.vailor.kingdom.domain.realm.Decree;
import com.vailor.kingdom.infrastructure.KingdomTags;
import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.realm.Town;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.biome.Biome;
import org.jspecify.annotations.Nullable;

/** Looks around for someone, and puts what they find in the terms the mind works with. */
final class Senses {
	private static final double SEES_DANGER_WITHIN = 24;
	private static final double ARCHERS_SEE_WITHIN = 36;
	/** Nobody ignores what is as near as this. */
	private static final double CLOSE = 7;
	private static final double SEEN_BY_MONSTERS_WITHIN = 16;
	private static final double COMPANY_WITHIN = 14;
	private static final double ALLIES_WITHIN = 12;
	private static final double HELPS_WITHIN = 24;
	private static final double STANDS_BY_WITHIN = 16;
	/** Someone who has a quarrel to end looks for a talk even if they are not lonely. */
	private static final double WANTS_TO_MAKE_UP = 3;
	/** Danger that went out of sight is still danger for this long. */
	private static final int REMEMBERS_DANGER_FOR = 60;
	private static final int REMEMBERS_ATTACKER_FOR = 120;

	/** @param company people free to talk to, {@code hurt} someone lying hurt whom nobody is helping */
	record Seen(Situation situation, @Nullable LivingEntity danger, List<Settler> company, @Nullable Settler hurt) {
	}

	private final Settler who;
	private @Nullable LivingEntity danger;
	private int dangerSeenAt;

	Senses(Settler who) {
		this.who = who;
	}

	Seen look(ServerLevel level, Town town, Subject subject, Temper temper, Set<Activity> blocked) {
		LivingEntity threat = danger(level, town, subject);
		List<Settler> others = town.bodies().stream().filter(other -> other != who && other.level() == level).toList();
		var company = new ArrayList<Settler>();
		Settler hurt = null;
		int allies = 0;
		double liking = 0;
		boolean friendInDanger = false;
		Settler toMakeUpWith = Together.toMakeUpWith(town, subject).orElse(null);
		for (Settler other : others) {
			double distance = other.distanceTo(who);
			if (other.isDown()) {
				boolean free = (other.helper() == null || other.helper() == who) && !who.hasGivenUpOn(other, town);
				if (free && distance <= HELPS_WITHIN && (hurt == null || distance < hurt.distanceTo(who))) {
					hurt = other;
				}
				continue;
			}
			if (distance <= ALLIES_WITHIN && other.isFighter()) {
				allies++;
			}
			if (distance <= STANDS_BY_WITHIN && other.isInDanger() && subject.bonds().with(other.subjectId()).isFriend()) {
				friendInDanger = true;
			}
			if (distance <= COMPANY_WITHIN && other.isFreeToTalkTo(who) && Together.areSpeaking(town, who, other)) {
				company.add(other);
				Bond bond = subject.bonds().with(other.subjectId());
				liking = Math.max(liking, other == toMakeUpWith ? WANTS_TO_MAKE_UP : bond.warmth());
			}
		}
		ServerPlayer ruler = town.ruler();
		double rulerDistance = ruler != null && ruler.level() == level && ruler.isAlive() ? ruler.distanceTo(who) : Double.POSITIVE_INFINITY;
		allies += rulerDistance <= ALLIES_WITHIN ? 1 : 0;

		Post post = town.postOf(subject).orElse(null);
		boolean workplaceSound = post != null && town.realm().building(subject.job().building()).filter(Building::isSound).isPresent();
		boolean food = subject.provisions() > 0 || town.realm().buildings().stream().anyMatch(building -> building.meals() > 0);
		Situation situation = Situation.at(Hours.ofDayTime(level.getOverworldClockTime()))
				.person(temper, subject.personality().seed())
				.needs(subject.needs())
				.raining(isRaining(level, who.blockPosition()))
				.post(post, workplaceSound, post == null ? 0 : subject.skills().at(post.id()))
				.home(subject.bed() != null)
				.food(food)
				.threat(threat == null ? null : new Threat(threat.distanceTo(who), strength(threat), Peace.isSpared(threat)))
				.health(who.getHealth() / who.getMaxHealth())
				.company(company.size(), liking)
				.allies(allies)
				.friendInDanger(friendInDanger)
				.hurtNearby(hurt == null ? Double.POSITIVE_INFINITY : hurt.distanceTo(who))
				.orders(subject.orders(), rulerDistance)
				.onLand(town.realm().contains(Spots.dimension(level), Spots.of(who.blockPosition())))
				.grief(subject.memories().grief())
				.spirits(who.spirits())
				.decrees(town.realm().inForce(Decree.CURFEW), town.realm().inForce(Decree.SHARED_MEALS))
				.feast(town.realm().feasts().stage(town.now()) != null)
				.alarm(town.realm().defence().isAlarmed(), town.realm().defence().isAlarmed() && Bells.leader(town) == who)
				.aloft(isAloft(level, town))
				.snag(blocked.contains(Activity.WORK) ? who.snag() : null)
				.blocked(blocked)
				.build();
		return new Seen(situation, threat, company, hurt);
	}

	/** Whether it rains on this place, roof or no roof: someone indoors knows about it too. */
	private static boolean isRaining(ServerLevel level, BlockPos pos) {
		return level.isRaining() && level.getBiome(pos).value().getPrecipitationAt(pos, level.getSeaLevel()) == Biome.Precipitation.RAIN;
	}

	/** The danger that matters most, and an invitation to every monster that sees them. */
	private @Nullable LivingEntity danger(ServerLevel level, Town town, Subject subject) {
		LivingEntity worst = null;
		double worstRank = Double.MAX_VALUE;
		boolean fighter = who.isFighter();
		double sees = who.isArcher() ? ARCHERS_SEE_WITHIN : SEES_DANGER_WITHIN;
		Towers.Place tower = Towers.under(level, town, who.blockPosition());
		boolean aloft = tower != null && tower.isUp(who.blockPosition());
		for (Mob mob : level.getEntitiesOfClass(Mob.class, who.getBoundingBox().inflate(sees, aloft ? 48 : 8, sees), Peace::isDangerous)) {
			if (Arrows.stance(who, mob, aloft) == null) {
				continue;
			}
			tempt(mob);
			if (fighter && !isTheirs(town, subject, mob, aloft)) {
				continue;
			}
			double rank = mob.distanceTo(who) / strength(mob) * (fighter ? urgency(town, mob) : 1);
			if (rank < worstRank) {
				worst = mob;
				worstRank = rank;
			}
		}
		LivingEntity attacker = who.getLastHurtByMob();
		if (worst == null && attacker != null && attacker.isAlive() && who.tickCount - who.getLastHurtByMobTimestamp() < REMEMBERS_ATTACKER_FOR
				&& !(attacker instanceof Settler) && !(attacker instanceof Player player && player.isCreative())) {
			worst = attacker;
		}
		if (worst != null) {
			danger = worst;
			dangerSeenAt = who.tickCount;
			if (town.realm().defence().isAlarmed() && !Peace.isSpared(worst)) {
				Bells.sighted(town, worst);
			}
		} else if (danger != null && (!danger.isAlive() || danger.level() != level || who.tickCount - dangerSeenAt > REMEMBERS_DANGER_FOR
				|| fighter && danger instanceof Mob mob && !isTheirs(town, subject, mob, aloft))) {
			danger = null;
		}
		return danger;
	}

	/** Whether a guard should see to this one: not if it is far outside the town, and not if enough others do. */
	private boolean isTheirs(Town town, Subject subject, Mob mob, boolean aloft) {
		if (mob.getTarget() == who || mob.distanceTo(who) <= CLOSE) {
			return true;
		}
		if (subject.orders() != Orders.FOLLOW && !town.realm().contains(Spots.dimension(who.level()), Spots.of(mob.blockPosition()))) {
			return false;
		}
		return aloft || others(town, mob) <= Math.round(strength(mob));
	}

	/** How many others are at it already, not counting archers, who are in nobody's way. */
	private long others(Town town, Mob mob) {
		return town.bodies().stream().filter(other -> other != who && other.decision().activity() == Activity.FIGHT && other.seen() != null
				&& other.seen().danger() == mob && !other.isArcher() && other.distanceTo(mob) < who.distanceTo(mob)).count();
	}

	/** Whoever is after someone who cannot help themselves comes first. */
	private double urgency(Town town, Mob mob) {
		LivingEntity prey = mob.getTarget();
		boolean helpless = prey instanceof Settler settler && !settler.isFighter() || prey instanceof Player;
		return (helpless ? 0.4 : 1) * (1 + 0.35 * others(town, mob));
	}

	private boolean isAloft(ServerLevel level, Town town) {
		Towers.Place tower = Towers.under(level, town, who.blockPosition());
		return tower != null && tower.isUp(who.blockPosition());
	}

	private void tempt(Mob monster) {
		if (monster.getTarget() == null && !monster.isNoAi() && monster.is(KingdomTags.HUNTS_PEOPLE)
				&& monster.distanceTo(who) <= SEEN_BY_MONSTERS_WITHIN) {
			monster.setTarget(who);
		}
	}

	/** How much of a match something is, a zombie being 1. */
	static double strength(LivingEntity danger) {
		if (danger instanceof Player) {
			return 2.5;
		}
		if (danger instanceof Creeper) {
			return 1.5;
		}
		double damage = danger.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE) ? danger.getAttributeValue(Attributes.ATTACK_DAMAGE) : 3;
		return Math.clamp(Math.sqrt(danger.getHealth() / 20 * Math.max(1, damage) / 3), 0.5, 6);
	}
}
