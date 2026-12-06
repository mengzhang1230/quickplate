export const login = (credentials) => { // 函数的具体作用是：具体任务是处理用户登录请求。
                                        // 它接收一个 credentials 参数（通常是一个包含用户名和密码的对象）

    const loginUrl = `/login?username=${credentials.username}&password=${credentials.password}`;
    // 这一行是在拼接地址。它把用户名和密码直接挂在 URL 后面发送给后端。

    // fetch ==> promise.then ==> promise.then

    return fetch(loginUrl, { //fetch() : 连接后端获取数据或发送信息
        method: "POST", // 告诉后端这是一个“提交数据”的操作
        headers: {
            "Content-Type": "application/json", // 告诉后端你发的是 JSON 格式的数据
        },
    }).then((response) => { // response 是 fetch 函数执行完后返回的一个对象（后端寄回来的快递包裹） ： 包含了信息： 
                            //  这趟任务成功了吗？， 包裹里装的是什么格式？ ， 具体的登录信息、用户信息等。

        //状态代码 正常返回：200 - 299 ：它是后端用一个数字来快速告诉前端“刚才的请求结果如何”。
        if(response.status < 200 || response.status >= 300){
            throw Error("failed to login");
        } 
    });
};

export const signup = (data) => {
    const signupUrl = "/signup";
    
    return fetch(signupUrl, {
    method: "POST",
    headers: {
    "Content-Type": "application/json",
    },
    body: JSON.stringify(data), // convert a JavaScript object (data) into a JSON string representation.
    }).then((response) => {
    if (response.status < 200 || response.status >= 300) {
    throw Error("Fail to sign up");
    }
    });
    };
    
    export const getMenus = (restId) => {
    return fetch(`/restaurant/${restId}/menu`).then((response) => {
    if (response.status < 200 || response.status >= 300) {
    throw Error("Fail to get menus");
    }
    
    return response.json(); // reads the response body and parses it as JSON, returns a promise that resolves with the result of parsing the body text as JSON
    });
    };
    
    /*
    
    What's the difference between JSON and JS Object?
    JSON - string, but it has the format of a obj i.e. {key: value}
    - key: must be double quoted
    
    JS Object - Object {key: value}
    - key: double quoted?
    
    */
    
    export const getRestaurants = () => {
    // 只取餐厅列表，不带菜品（菜品等用户选中餐厅后再用 getMenus 请求）
    return fetch("/restaurants").then((response) => {
    if (response.status < 200 || response.status >= 300) {
    throw Error("Fail to get restaurants");
    }
    
    return response.json();
    });
    };
    
    export const getCart = () => {
    return fetch("/cart").then((response) => {
    if (response.status < 200 || response.status >= 300) {
    throw Error("Fail to get shopping cart data");
    }
    
    return response.json();
    });
    };
    
    export const checkout = () => {
    return fetch("/cart/checkout", {
    method: "POST",
    headers: {
    "Content-Type": "application/json",
    },
    }).then((response) => {
    if (response.status < 200 || response.status >= 300) {
    throw Error("Fail to checkout");
    }
    });
    };
    
    export const addItemToCart = (itemId) => {
    const payload = {
    menu_id: itemId,
    };
    
    return fetch(`/cart`, {
    method: "POST",
    headers: {
    "Content-Type": "application/json",
    },
    body: JSON.stringify(payload),
    }).then((response) => {
    if (response.status < 200 || response.status >= 300) {
    throw Error("Fail to add menu item to shopping cart");
    }
    });
    };
    



