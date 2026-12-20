package me.ibrahimyilmaz.kiel.core

import androidx.collection.SimpleArrayMap

class RecyclerViewHolderRenderer<T : Any, VH : RecyclerViewHolder<T>>(
    private val itemTypes:
        SimpleArrayMap<Class<*>, Int>,
    private val bindViewHolderListeners:
        SimpleArrayMap<Class<*>, OnBindViewHolder<T, RecyclerViewHolder<T>>>,
    private val viewHolderBoundWithPayloadListeners:
        SimpleArrayMap<Class<*>, OnBindViewHolderWithPayload<T, RecyclerViewHolder<T>>>,
    private val viewTypeConditions:
        SimpleArrayMap<Class<*>, MutableList<Pair<Int, ViewTypeCondition<T>?>>> =
            SimpleArrayMap(),
    private val bindViewHolderListenersByViewType:
        SimpleArrayMap<Int, OnBindViewHolder<T, RecyclerViewHolder<T>>> =
            SimpleArrayMap(),
    private val viewHolderBoundWithPayloadListenersByViewType:
        SimpleArrayMap<Int, OnBindViewHolderWithPayload<T, RecyclerViewHolder<T>>> =
            SimpleArrayMap()
) {

    fun getItemViewType(t: T): Int {
        val conditions = viewTypeConditions[t.javaClass]
        if (!conditions.isNullOrEmpty()) {
            val unconditionalViewType = conditions
                .firstOrNull { (_, condition) -> condition == null }
                ?.first
            return checkNotNull(unconditionalViewType) {
                "Item Type is not defined for ${t.javaClass.name}"
            }
        }
        return checkNotNull(itemTypes[t.javaClass]) {
            "Item Type is not defined for ${t.javaClass.name}"
        }
    }

    fun getItemViewType(position: Int, item: T): Int {
        val conditions = viewTypeConditions[item.javaClass]
        if (conditions.isNullOrEmpty()) {
            return getItemViewType(item)
        }
        val matchedViewType = conditions
            .firstOrNull { (_, condition) -> condition?.invoke(position, item) ?: true }
            ?.first
        return checkNotNull(matchedViewType) {
            "Item Type is not defined for ${item.javaClass.name} at position $position: " +
                "no registered view type condition matched"
        }
    }

    fun renderViewHolder(
        holder: VH,
        position: Int,
        item: T
    ) = holder.bind(position, item).also {
        onBindViewHolderListener(position, item)?.invoke(holder, position, item)
    }

    fun renderViewHolder(
        holder: VH,
        position: Int,
        item: T,
        payloads: List<Any>
    ) {
        if (payloads.isEmpty()) {
            renderViewHolder(holder, position, item)
        } else {
            holder.bind(position, item, payloads).also {
                onBindViewHolderWithPayloadListener(position, item)?.invoke(
                    holder,
                    position,
                    item,
                    payloads
                )
            }
        }
    }

    private fun onBindViewHolderListener(
        position: Int,
        item: T
    ): OnBindViewHolder<T, RecyclerViewHolder<T>>? {
        if (viewTypeConditions[item.javaClass].isNullOrEmpty()) {
            return bindViewHolderListeners[item.javaClass]
        }
        return bindViewHolderListenersByViewType[getItemViewType(position, item)]
    }

    private fun onBindViewHolderWithPayloadListener(
        position: Int,
        item: T
    ): OnBindViewHolderWithPayload<T, RecyclerViewHolder<T>>? {
        if (viewTypeConditions[item.javaClass].isNullOrEmpty()) {
            return viewHolderBoundWithPayloadListeners[item.javaClass]
        }
        return viewHolderBoundWithPayloadListenersByViewType[getItemViewType(position, item)]
    }
}
