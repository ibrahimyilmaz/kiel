package me.ibrahimyilmaz.kiel.core

import android.view.View
import androidx.annotation.LayoutRes
import androidx.collection.SimpleArrayMap
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView

typealias AreItemsTheSame<T> = (old: T, new: T) -> Boolean
typealias AreContentsTheSame<T> = (old: T, new: T) -> Boolean
typealias GetChangePayload<T> = (oldItem: T, newItem: T) -> Any?
typealias ViewTypeCondition<T> = (position: Int, item: T) -> Boolean

class AdapterBuilder<T : Any> {

    private var itemDiffUtil: DiffUtil.ItemCallback<T>? = null

    private val viewHolderMap =
        SimpleArrayMap<Int, ViewHolderFactory<T, RecyclerViewHolder<T>>>()

    private val layoutResourceMap =
        SimpleArrayMap<Class<*>, Int>()

    private val viewHolderCreatedListeners =
        SimpleArrayMap<Int, OnViewHolderCreated<RecyclerViewHolder<T>>>()

    private val onBindViewHolderListeners =
        SimpleArrayMap<Class<*>, OnBindViewHolder<T, RecyclerViewHolder<T>>>()

    private val onBindViewHolderWithPayloadListeners =
        SimpleArrayMap<Class<*>, OnBindViewHolderWithPayload<T, RecyclerViewHolder<T>>>()

    private val viewTypeConditions =
        SimpleArrayMap<Class<*>, MutableList<Pair<Int, ViewTypeCondition<T>?>>>()

    private val onBindViewHolderListenersByViewType =
        SimpleArrayMap<Int, OnBindViewHolder<T, RecyclerViewHolder<T>>>()

    private val onBindViewHolderWithPayloadListenersByViewType =
        SimpleArrayMap<Int, OnBindViewHolderWithPayload<T, RecyclerViewHolder<T>>>()

    fun registerLayoutResource(
        type: Class<*>,
        layoutResource: Int
    ) {
        layoutResourceMap.put(type, layoutResource)
    }

    fun registerViewHolderFactory(
        layoutResource: Int,
        viewHolderFactory: ViewHolderFactory<T, RecyclerViewHolder<T>>
    ) {
        viewHolderMap.put(
            layoutResource,
            viewHolderFactory
        )
    }

    fun registerViewHolderCreatedListener(
        layoutResource: Int,
        value: OnViewHolderCreated<RecyclerViewHolder<T>>
    ) {
        viewHolderCreatedListeners.put(
            layoutResource,
            value
        )
    }

    fun registerViewHolderBoundListener(
        type: Class<*>,
        value: OnBindViewHolder<T, RecyclerViewHolder<T>>
    ) {
        onBindViewHolderListeners.put(
            type,
            value
        )
    }

    fun registerViewHolderBoundWithPayloadListener(
        type: Class<*>,
        value: OnBindViewHolderWithPayload<T, RecyclerViewHolder<T>>
    ) {
        onBindViewHolderWithPayloadListeners.put(
            type,
            value
        )
    }

    fun registerViewTypeCondition(
        type: Class<*>,
        layoutResource: Int,
        condition: ViewTypeCondition<T>?
    ) {
        val conditions = viewTypeConditions[type]
            ?: mutableListOf<Pair<Int, ViewTypeCondition<T>?>>().also {
                viewTypeConditions.put(type, it)
            }
        conditions.add(layoutResource to condition)
    }

    fun registerViewHolderBoundListener(
        layoutResource: Int,
        value: OnBindViewHolder<T, RecyclerViewHolder<T>>
    ) {
        onBindViewHolderListenersByViewType.put(
            layoutResource,
            value
        )
    }

    fun registerViewHolderBoundWithPayloadListener(
        layoutResource: Int,
        value: OnBindViewHolderWithPayload<T, RecyclerViewHolder<T>>
    ) {
        onBindViewHolderWithPayloadListenersByViewType.put(
            layoutResource,
            value
        )
    }

    fun diff(lambda: () -> DiffUtil.ItemCallback<T>) {
        this.itemDiffUtil = lambda()
    }

    fun diff(
        areItemsTheSame: AreItemsTheSame<T>,
        areContentsTheSame: AreContentsTheSame<T>,
        getChangePayload: GetChangePayload<T>? = null
    ) {
        itemDiffUtil = object : DiffUtil.ItemCallback<T>() {
            override fun areItemsTheSame(
                oldItem: T,
                newItem: T
            ) = areItemsTheSame(oldItem, newItem)

            override fun areContentsTheSame(
                oldItem: T,
                newItem: T
            ) = areContentsTheSame(oldItem, newItem)

            override fun getChangePayload(oldItem: T, newItem: T) =
                getChangePayload?.let { it(oldItem, newItem) } ?: super.getChangePayload(
                    oldItem,
                    newItem
                )
        }
    }

    /**
     * Registers a view type for items of type [P].
     *
     * [condition] decides whether this registration applies to an item at a
     * given position. Conditions registered for the same item type are
     * evaluated in registration order and the first match wins, so a
     * registration without a condition should be placed last if it is used
     * as a fallback. For example, a head layout on odd positions and a sub
     * layout on even positions for the same item type:
     *
     * ```
     * register(
     *     viewHolder = ::HeadViewHolder,
     *     layoutResource = R.layout.adapter_head_item,
     *     condition = { position, _ -> position % 2 == 1 }
     * )
     * register(
     *     viewHolder = ::SubViewHolder,
     *     layoutResource = R.layout.adapter_sub_item,
     *     condition = { position, _ -> position % 2 == 0 }
     * )
     * ```
     *
     * Because the layout resource is used as the item view type, each
     * conditional registration for the same item type needs its own
     * [layoutResource].
     */
    inline fun <reified P : T, reified VH : RecyclerViewHolder<P>> register(
        crossinline viewHolder: ViewHolderCreator<VH>,
        @LayoutRes
        layoutResource: Int,
        noinline condition: ViewTypeCondition<P>? = null,
        noinline onViewHolderCreated: OnViewHolderCreated<VH>? = null,
        noinline onBindViewHolder: OnBindViewHolder<P, VH>? = null,
        noinline onBindViewHolderWithPayload: OnBindViewHolderWithPayload<P, VH>? = null
    ) {
        val itemType = P::class.java

        val viewHolderFactory = object : ViewHolderFactory<P, VH> {
            override fun instantiate(view: View): VH = viewHolder(view)
        }

        registerViewHolderFactory(layoutResource, viewHolderFactory)

        registerLayoutResource(itemType, layoutResource)

        val viewTypeCondition: ViewTypeCondition<T>? = condition?.let { predicate ->
            { position, item -> predicate(position, item as P) }
        }
        registerViewTypeCondition(itemType, layoutResource, viewTypeCondition)

        onViewHolderCreated?.let {
            val onViewHolderCreatedListener = object : OnViewHolderCreated<RecyclerViewHolder<T>> {
                override fun invoke(viewHolder: RecyclerViewHolder<T>) =
                    it(viewHolder as VH)
            }

            registerViewHolderCreatedListener(layoutResource, onViewHolderCreatedListener)
        }

        onBindViewHolder?.let {
            val onBindViewHolderListener = object : OnBindViewHolder<T, RecyclerViewHolder<T>> {
                override fun invoke(viewHolder: RecyclerViewHolder<T>, position: Int, item: T) =
                    it(viewHolder as VH, position, item as P)
            }

            registerViewHolderBoundListener(itemType, onBindViewHolderListener)
            registerViewHolderBoundListener(layoutResource, onBindViewHolderListener)
        }

        onBindViewHolderWithPayload?.let {
            val onBindViewHolderWithPayloadListener =
                object : OnBindViewHolderWithPayload<T, RecyclerViewHolder<T>> {
                    override fun invoke(
                        viewHolder: RecyclerViewHolder<T>,
                        position: Int,
                        item: T,
                        payloads: List<Any>
                    ) = it(viewHolder as VH, position, item as P, payloads)
                }

            registerViewHolderBoundWithPayloadListener(
                itemType,
                onBindViewHolderWithPayloadListener
            )
            registerViewHolderBoundWithPayloadListener(
                layoutResource,
                onBindViewHolderWithPayloadListener
            )
        }
    }

    fun build(
        factory: AdapterFactory<T, RecyclerView.Adapter<RecyclerViewHolder<T>>>
    ) = factory.create(
        RecyclerViewHolderManager(
            RecyclerViewHolderFactory(
                viewHolderMap,
                viewHolderCreatedListeners
            ),
            RecyclerViewHolderRenderer(
                layoutResourceMap,
                onBindViewHolderListeners,
                onBindViewHolderWithPayloadListeners,
                viewTypeConditions,
                onBindViewHolderListenersByViewType,
                onBindViewHolderWithPayloadListenersByViewType
            )
        ),
        itemDiffUtil
    )
}