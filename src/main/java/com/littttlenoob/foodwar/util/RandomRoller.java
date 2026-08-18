package com.littttlenoob.foodwar.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

public class RandomRoller {

    public static int weightRoll(List<Integer> list) {
        int size = list.size();
        if (size <= 1) {
            return 0; // 没有别的项可选，只能返回0
        }
        int weight;
        int weightSum = 0;
        List<Integer> weightList = new ArrayList<>(size);
        for (Integer tempWeight : list) {
            weightSum = weightSum + tempWeight;
            if (tempWeight <= 0) {
                weightList.add(0);
            } else {
                weightList.add(weightSum);
            }
        }
        if (weightSum == 0) {
            return ThreadLocalRandom.current().nextInt(size);
        } else {
            Random random = new Random();
            int target = 1;
            if (weightSum >= 2) {
                target = random.nextInt(1, weightSum);
            }

            for (int i = 0; i < size; i++) {
                weight = weightList.get(i);
                if (target <= weight) {
                    return i;
                }
            }
        }
        throw new IllegalStateException("权重算法出错，未命中任何项");
    }

    public static int weightOtherRoll(List<Integer> list, int index) {
        int size = list.size();
        if (size <= 1) {
            return index; // 没有别的项可选，只能返回自己
        }
        int weight;
        int weightSum = 0;
        List<Integer> weightList = new ArrayList<>(list);
        weightList.set(index, 0);
        for (int i = 0; i < size; i++) {
            weight = weightList.get(i);
            weightSum = weightSum + weight;
            if (weight <= 0) {
                weightList.set(i, 0);
            } else {
                weightList.set(i, weightSum);
            }
        }
        if (weightSum == 0) {
            int targetIndex;
            do {
                targetIndex = ThreadLocalRandom.current().nextInt(size);
            } while (targetIndex == index);
            return targetIndex;
        } else {
            Random random = new Random();
            int target = 1;
            if (weightSum >= 2) {
                target = random.nextInt(1, weightSum);
            }

            for (int i = 0; i < size; i++) {
                weight = weightList.get(i);
                if (target <= weight) {
                    return i;
                }
            }
        }
        throw new IllegalStateException("权重算法出错，未命中任何项");
    }
}
